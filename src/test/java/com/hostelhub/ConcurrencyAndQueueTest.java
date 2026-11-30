package com.hostelhub;

import com.hostelhub.concurrency.*;
import org.junit.jupiter.api.Test;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;

class ConcurrencyAndQueueTest {
    @Test void onlyOneThreadGetsLastBed()throws Exception{RoomCapacity room=new RoomCapacity(1,0);CountDownLatch gate=new CountDownLatch(1);AtomicInteger wins=new AtomicInteger();Runnable r=()->{try{gate.await();if(room.allocate())wins.incrementAndGet();}catch(InterruptedException e){Thread.currentThread().interrupt();}};Thread a=new Thread(r),b=new Thread(r);a.start();b.start();gate.countDown();a.join();b.join();assertEquals(1,wins.get());assertEquals(1,room.occupants());}
    @Test void consumerProcessesQueuedTask()throws Exception{BoundedTaskQueue<String> q=new BoundedTaskQueue<>(1);q.put("task");assertEquals("task",q.take());q.close();assertNull(q.take());}
}
