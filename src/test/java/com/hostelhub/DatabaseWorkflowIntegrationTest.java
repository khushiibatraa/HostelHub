package com.hostelhub;

import com.hostelhub.config.DatabaseConnection;
import com.hostelhub.dao.AdminDao;
import com.hostelhub.model.LeaveRequest;
import com.hostelhub.service.HostelService;
import com.hostelhub.service.LeaveService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.sql.*;
import java.time.LocalDate;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/** Run only against an explicitly configured disposable/test database. */
@EnabledIfEnvironmentVariable(named = "HOSTELHUB_RUN_DB_TESTS", matches = "true")
class DatabaseWorkflowIntegrationTest {
    private final HostelService service = new HostelService();
    private final AdminDao admin = new AdminDao();
    private String suffix;
    private long hostelId, roomOne, roomTwo, studentOne, studentTwo;

    @BeforeEach void setUp() throws Exception {
        suffix = UUID.randomUUID().toString().substring(0, 8);
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement p = c.prepareStatement("INSERT INTO hostels(name,address) VALUES(?,?)", Statement.RETURN_GENERATED_KEYS)) {
            p.setString(1,"Test hostel " + suffix); p.setString(2,"Integration test fixture"); p.executeUpdate();
            try (ResultSet r = p.getGeneratedKeys()) { r.next(); hostelId = r.getLong(1); }
        }
        roomOne = createRoom("101",1); roomTwo = createRoom("102",2);
        studentOne = createStudent("one"); studentTwo = createStudent("two");
    }

    @AfterEach void tearDown() throws Exception {
        try (Connection c = DatabaseConnection.getConnection()) {
            for (String sql : new String[]{
                    "DELETE FROM leave_requests WHERE student_id IN (?,?)",
                    "DELETE FROM allocation_history WHERE allocation_id IN (SELECT id FROM allocations WHERE student_id IN (?,?))",
                    "DELETE FROM room_change_requests WHERE student_id IN (?,?)",
                    "DELETE FROM complaints WHERE student_id IN (?,?)",
                    "DELETE FROM roommate_requests WHERE sender_id IN (?,?) OR receiver_id IN (?,?)",
                    "DELETE FROM roommate_preferences WHERE student_id IN (?,?)",
                    "DELETE FROM allocations WHERE student_id IN (?,?)",
                    "DELETE FROM students WHERE id IN (?,?)",
                    "DELETE FROM rooms WHERE id IN (?,?)",
                    "DELETE FROM hostels WHERE id=?"}) {
                try (PreparedStatement p = c.prepareStatement(sql)) {
                    int count = sql.contains("roommate_requests") ? 4 : sql.contains("hostels WHERE") ? 1 : 2;
                    for (int i=1;i<=count;i++) p.setLong(i,sql.contains("hostels WHERE")?hostelId:i%2==1?studentOne:studentTwo);
                    p.executeUpdate();
                }
            }
        }
    }

    private long createRoom(String number,int capacity)throws SQLException{
        try(Connection c=DatabaseConnection.getConnection();PreparedStatement p=c.prepareStatement("INSERT INTO rooms(hostel_id,room_number,room_type,capacity) VALUES(?,?,'TEST',?)",Statement.RETURN_GENERATED_KEYS)){
            p.setLong(1,hostelId);p.setString(2,number);p.setInt(3,capacity);p.executeUpdate();try(ResultSet r=p.getGeneratedKeys()){r.next();return r.getLong(1);}
        }
    }
    private long createStudent(String label)throws SQLException{
        try{return service.register("Test "+label,"T-"+suffix+"-"+label,label+"-"+suffix+"@example.test","000", "test-password-123");}
        catch(IllegalArgumentException e){throw e;}
    }
    private long allocationId(long student)throws SQLException{return scalar("SELECT id FROM allocations WHERE student_id=? AND status='PENDING'",student);}
    private long scalar(String sql,long value)throws SQLException{try(Connection c=DatabaseConnection.getConnection();PreparedStatement p=c.prepareStatement(sql)){p.setLong(1,value);try(ResultSet r=p.executeQuery()){if(!r.next())throw new SQLException("Expected fixture row missing");return r.getLong(1);}}}

    @Test void registrationDuplicatePreventionAndLoginWork()throws Exception{
        assertTrue(service.login("one-"+suffix+"@example.test","test-password-123")>0);
        assertEquals(-1,service.login("one-"+suffix+"@example.test","wrong-password"));
        assertThrows(SQLException.class,()->service.register("Duplicate","T-"+suffix+"-one","one-"+suffix+"@example.test","000","another-password"));
    }

    @Test void allocationApprovalAndSingleActiveAllocationAreEnforced()throws Exception{
        service.request(studentOne,roomOne);service.decide(allocationId(studentOne),true);
        assertThrows(SQLException.class,()->service.request(studentOne,roomTwo));
        assertEquals(studentOne,scalar("SELECT student_id FROM allocations WHERE status='APPROVED' AND room_id=?",roomOne));
    }

    @Test void fullRoomRejectsAnotherAllocationRequest()throws Exception{
        service.request(studentOne,roomOne);service.decide(allocationId(studentOne),true);
        assertThrows(SQLException.class,()->service.request(studentTwo,roomOne));
    }

    @Test void simultaneousLastBedApprovalsCannotOverbook()throws Exception{
        service.request(studentOne,roomOne);service.request(studentTwo,roomOne);
        long first=allocationId(studentOne),second;
        try(Connection c=DatabaseConnection.getConnection();PreparedStatement p=c.prepareStatement("SELECT id FROM allocations WHERE student_id=? AND status='PENDING'")){p.setLong(1,studentTwo);try(ResultSet r=p.executeQuery()){r.next();second=r.getLong(1);}}
        CountDownLatch gate=new CountDownLatch(1);AtomicInteger successes=new AtomicInteger(),failures=new AtomicInteger();
        Runnable a=()->approveAtGate(first,gate,successes,failures),b=()->approveAtGate(second,gate,successes,failures);
        Thread t1=new Thread(a),t2=new Thread(b);t1.start();t2.start();gate.countDown();t1.join();t2.join();
        assertEquals(1,successes.get());assertEquals(1,failures.get());assertEquals(1,scalar("SELECT COUNT(*) FROM allocations WHERE room_id=? AND status='APPROVED'",roomOne));
    }
    private void approveAtGate(long id,CountDownLatch gate,AtomicInteger successes,AtomicInteger failures){try{gate.await();service.decide(id,true);successes.incrementAndGet();}catch(Exception e){failures.incrementAndGet();} }

    @Test void roommateRequestNeedsReceiverAcceptance()throws Exception{
        savePreferences(studentOne);savePreferences(studentTwo);service.sendRoommateRequest(studentOne,studentTwo);
        long request=scalar("SELECT id FROM roommate_requests WHERE sender_id=? AND status='PENDING'",studentOne);
        service.respondRoommate(studentTwo,request,true);
        assertEquals("ACCEPTED",text("SELECT status FROM roommate_requests WHERE id=?",request));
    }
    private void savePreferences(long id)throws SQLException{service.preferences(id,"moderate","silent study","early","very clean","silence");}

    @Test void complaintCanBeUpdatedByAdministration()throws Exception{
        service.complaint(studentOne,"Maintenance","Leaking tap");long id=scalar("SELECT id FROM complaints WHERE student_id=?",studentOne);
        service.updateComplaint(id,"RESOLVED","Repaired");assertEquals("RESOLVED",text("SELECT status FROM complaints WHERE id=?",id));
    }

    @Test void roomChangeMovesTheExistingAllocationAtomically()throws Exception{
        long allocation;
        try(Connection c=DatabaseConnection.getConnection();PreparedStatement p=c.prepareStatement("INSERT INTO allocations(student_id,room_id,status) VALUES(?,?,'APPROVED')",Statement.RETURN_GENERATED_KEYS)){
            p.setLong(1,studentOne);p.setLong(2,roomOne);p.executeUpdate();try(ResultSet r=p.getGeneratedKeys()){r.next();allocation=r.getLong(1);}
        }
        service.changeRequest(studentOne,roomTwo,"Need a quieter room");long change=scalar("SELECT id FROM room_change_requests WHERE student_id=?",studentOne);
        service.decideRoomChange(change,true,"Approved");assertEquals(roomTwo,scalar("SELECT room_id FROM allocations WHERE id=?",allocation));
        assertEquals("APPROVED",text("SELECT status FROM room_change_requests WHERE id=?",change));
    }

    @Test void hostelSeparationBlocksIncompatibleAllocationAndRoommateRequests() throws Exception {
        service.assignHostelEligibility(studentOne, "BOYS");
        service.assignHostelEligibility(studentTwo, "GIRLS");
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement p = c.prepareStatement("UPDATE hostels SET gender_policy = 'GIRLS' WHERE id = ?")) {
            p.setLong(1, hostelId);
            p.executeUpdate();
        }
        assertThrows(SQLException.class, () -> service.request(studentOne, roomOne));
        assertDoesNotThrow(() -> service.request(studentTwo, roomOne));

        savePreferences(studentOne);
        savePreferences(studentTwo);
        assertThrows(SQLException.class, () -> service.sendRoommateRequest(studentOne, studentTwo));
    }

    @Test void leaveWorkflowSupportsApplyApproveAndReturn() throws Exception {
        LeaveService leaveService = new LeaveService();
        LeaveRequest created = leaveService.applyForLeave(
                studentOne, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 3), "Home", "Break");
        assertEquals(LeaveRequest.Status.PENDING, created.status());
        leaveService.decideLeave(created.id(), true, "Approved");
        assertEquals(1, leaveService.getOverdueLeaves(LocalDate.of(2026, 12, 4)).size());
        leaveService.recordStudentReturn(studentOne, created.id(), LocalDate.of(2026, 12, 3));
        assertEquals("COMPLETED", text("SELECT status FROM leave_requests WHERE id=?", created.id()));
    }

    private String text(String sql,long id)throws SQLException{try(Connection c=DatabaseConnection.getConnection();PreparedStatement p=c.prepareStatement(sql)){p.setLong(1,id);try(ResultSet r=p.executeQuery()){r.next();return r.getString(1);}}}
}
