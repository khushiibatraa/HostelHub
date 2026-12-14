package com.hostelhub;

import com.hostelhub.model.Room;
import com.hostelhub.util.PasswordUtil;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DomainRulesTest {
    @Test void availableBedsNeverGoBelowZero(){assertEquals(2,new Room(1,1,"101","DOUBLE",2,0).availableBeds());assertEquals(0,new Room(1,1,"101","DOUBLE",2,3).availableBeds());}
    @Test void passwordHashesAreSaltedAndVerifiable(){String first=PasswordUtil.hash("long-example-password");String second=PasswordUtil.hash("long-example-password");assertNotEquals(first,second);assertTrue(PasswordUtil.verify("long-example-password",first));assertFalse(PasswordUtil.verify("incorrect",first));}
}
