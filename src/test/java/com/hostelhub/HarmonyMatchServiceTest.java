package com.hostelhub;

import com.hostelhub.service.HarmonyMatchService;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class HarmonyMatchServiceTest {
    private final HarmonyMatchService service=new HarmonyMatchService();
    @Test void exactPreferencesScoreOneHundred(){var p=new HarmonyMatchService.Preferences("moderate","silent study","early","very clean","silence");assertEquals(100,service.compare(p,p).score());assertEquals("Highly Compatible",service.compare(p,p).category());}
    @Test void distantPreferencesScoreZero(){var a=new HarmonyMatchService.Preferences("early sleeper","silent study","early","very clean","silence");var b=new HarmonyMatchService.Preferences("night owl","frequent group study","late","relaxed","comfortable with noise");var r=service.compare(a,b);assertEquals(0,r.score());assertEquals("Low",r.category());}
    @Test void adjacentPreferencesReceivePartialCredit(){var a=new HarmonyMatchService.Preferences("early sleeper","silent study","early","very clean","silence");var b=new HarmonyMatchService.Preferences("moderate","silent study","moderate","very clean","silence");assertEquals(6500.0/85.0,service.compare(a,b).score(),0.0001);}
}
