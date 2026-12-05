package com.xanfiend.tftoverlay;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import static org.junit.Assert.*;

/**
 * RemoteData.validate() is the guard that prevents a truncated or garbled
 * network fetch from overwriting the bundled set data.
 * Robolectric runner for real org.json; validate() itself has no Android calls.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class RemoteDataTest {

    // ---- helpers ----

    /** Build a minimal valid payload: setName + 6-element champs (tier 0 empty,
     *  tiers 1-5 each with one champ) + 6-element size. */
    private static JSONObject valid() throws Exception {
        JSONObject o = new JSONObject();
        o.put("setName", "Set 17");
        JSONArray champs = new JSONArray();
        champs.put(new JSONArray());                     // tier 0: empty placeholder
        for (int t = 1; t <= 5; t++) {
            JSONArray tier = new JSONArray();
            tier.put("Champ" + t);
            champs.put(tier);
        }
        o.put("champs", champs);
        JSONArray size = new JSONArray();
        for (int i = 0; i < 6; i++) size.put(t1SizeFor(i));
        o.put("size", size);
        return o;
    }

    private static int t1SizeFor(int i) { return i == 0 ? 0 : (30 - i * 3); }

    // ---- valid case ----

    @Test public void validPayloadPasses() throws Exception {
        assertTrue(RemoteData.validate(valid()));
    }

    @Test public void tier0EmptyIsOk() throws Exception {
        // index 0 is explicitly NOT required to be non-empty
        JSONObject o = valid();
        assertTrue(RemoteData.validate(o)); // already has empty tier 0 — just confirm
    }

    // ---- required field missing ----

    @Test public void missingSetNameFails() throws Exception {
        JSONObject o = valid();
        o.remove("setName");
        assertFalse(RemoteData.validate(o));
    }

    @Test public void missingChampsFails() throws Exception {
        JSONObject o = valid();
        o.remove("champs");
        assertFalse(RemoteData.validate(o));
    }

    @Test public void missingSizeFails() throws Exception {
        JSONObject o = valid();
        o.remove("size");
        assertFalse(RemoteData.validate(o));
    }

    // ---- wrong array lengths ----

    @Test public void champsShortFails() throws Exception {
        JSONObject o = valid();
        // replace champs with only 5 entries
        JSONArray short5 = new JSONArray();
        for (int t = 1; t <= 5; t++) { JSONArray tier = new JSONArray(); tier.put("C"+t); short5.put(tier); }
        o.put("champs", short5);
        assertFalse(RemoteData.validate(o));
    }

    @Test public void sizeLongFails() throws Exception {
        JSONObject o = valid();
        JSONArray size7 = new JSONArray();
        for (int i = 0; i < 7; i++) size7.put(10);
        o.put("size", size7);
        assertFalse(RemoteData.validate(o));
    }

    // ---- 7-cost sets: 8-element champs/size (empty tier 6, 7-costs at index 7) ----

    private static JSONObject withSevenCost() throws Exception {
        JSONObject o = valid();
        o.getJSONArray("champs").put(new JSONArray());                       // tier 6: none
        JSONArray seven = new JSONArray(); seven.put("Sona"); seven.put("Rakan");
        o.getJSONArray("champs").put(seven);                                 // tier 7
        JSONArray size = o.getJSONArray("size"); size.put(0); size.put(6);
        return o;
    }

    @Test public void sevenCostPayloadPasses() throws Exception {
        assertTrue(RemoteData.validate(withSevenCost()));
    }

    @Test public void sevenCostSizeMustMatchChamps() throws Exception {
        JSONObject o = withSevenCost();
        o.put("size", valid().getJSONArray("size"));    // 6 sizes vs 8 tiers
        assertFalse(RemoteData.validate(o));
    }

    @Test public void nineTiersFails() throws Exception {
        JSONObject o = withSevenCost();
        o.getJSONArray("champs").put(new JSONArray());
        o.getJSONArray("size").put(0);
        assertFalse(RemoteData.validate(o));
    }

    @Test public void sevenCostRosterShapePasses() throws Exception {
        assertTrue(RemoteData.validRosterShape(withSevenCost()));
    }

    @Test public void zeroPoolSizeFails() throws Exception {
        JSONObject o = valid();
        o.getJSONArray("size").put(3, 0);
        assertFalse(RemoteData.validate(o));
    }

    @Test public void nonNumericPoolSizeFailsAtSyncTime() throws Exception {
        org.json.JSONObject o = new org.json.JSONObject(
            "{\"setName\":\"S\",\"champs\":[[],[\"A\"],[\"B\"],[\"C\"],[\"D\"],[\"E\"]],"
            + "\"size\":[0,30,25,\"x\",10,9]}");
        assertFalse(RemoteData.validate(o));
    }

    @Test public void positiveRequiresEveryTierOneToFive(){
        assertTrue(RemoteData.positive(new int[]{0, 30, 25, 18, 10, 9}));
        assertFalse(RemoteData.positive(new int[]{0, 30, 0, 18, 10, 9}));
        assertFalse(RemoteData.positive(new int[]{0, 30, 25}));
    }

    // ---- empty tier 1-5 ----

    @Test public void emptyTierOneFails() throws Exception {
        JSONObject o = valid();
        JSONArray champs = o.getJSONArray("champs");
        champs.put(1, new JSONArray()); // replace tier 1 with empty array
        assertFalse(RemoteData.validate(o));
    }

    @Test public void emptyTierFiveFails() throws Exception {
        JSONObject o = valid();
        JSONArray champs = o.getJSONArray("champs");
        champs.put(5, new JSONArray());
        assertFalse(RemoteData.validate(o));
    }

    @Test public void nullTierTwoFails() throws Exception {
        // optJSONArray returns null when slot holds a non-array value
        JSONObject o = valid();
        JSONArray champs = o.getJSONArray("champs");
        champs.put(2, "not-an-array");
        assertFalse(RemoteData.validate(o));
    }

    // ---- extra fields are tolerated ----

    @Test public void extraFieldsIgnored() throws Exception {
        JSONObject o = valid();
        o.put("gods", new JSONArray());
        o.put("patch", "15.10");
        o.put("version", 42);
        assertTrue(RemoteData.validate(o));
    }

    // ---- apply(): a bad event block must not cost the valid main set ----

    private static JSONObject eventBlock(int tiers, int sizeLen) throws Exception {
        JSONObject ev = new JSONObject();
        ev.put("name", "TestEvent");
        JSONArray champs = new JSONArray();
        champs.put(new JSONArray());
        for (int t = 1; t < tiers; t++) champs.put(new JSONArray().put("Ev" + t));
        ev.put("champs", champs);
        if (sizeLen > 0) {
            JSONArray size = new JSONArray();
            for (int i = 0; i < sizeLen; i++) size.put(i == 0 ? 0 : 10);
            ev.put("size", size);
        }
        return ev;
    }

    private static void applyKeepingSetData(JSONObject o, Runnable check) throws Exception {
        String name = SetData.SET_NAME; int[] size = SetData.SIZE; String[][] champs = SetData.CHAMPS;
        try {
            assertTrue(RemoteData.apply(o));
            check.run();
        } finally {
            SetData.SET_NAME = name; SetData.SIZE = size; SetData.CHAMPS = champs;
            SetData.EVENT_NAME = null; SetData.EVENT_SIZE = null;
            SetData.EVENT_CHAMPS = null; SetData.EVENT_GODS = null;
        }
    }

    @Test public void badEventTierStillAppliesMainSet() throws Exception {
        JSONObject o = valid();
        JSONObject ev = eventBlock(8, 8);
        ev.getJSONArray("champs").put(6, JSONObject.NULL);   // tier 6 is not an array
        o.put("event", ev);
        applyKeepingSetData(o, () -> {
            assertEquals("Set 17", SetData.SET_NAME);
            assertNull(SetData.EVENT_CHAMPS);
        });
    }

    @Test public void eventWithSizeRowShorterThanTiersIsDropped() throws Exception {
        JSONObject o = valid();
        o.put("event", eventBlock(8, 0));   // 8 tiers, no size row, main size has 6
        applyKeepingSetData(o, () -> {
            assertEquals("Set 17", SetData.SET_NAME);
            assertNull(SetData.EVENT_CHAMPS);
        });
    }

    @Test public void goodEventIsKept() throws Exception {
        JSONObject o = valid();
        o.put("event", eventBlock(6, 6).put("size", new JSONArray().put(0).put(30).put(25).put(18).put(10).put(9)));
        applyKeepingSetData(o, () -> {
            assertNotNull(SetData.EVENT_CHAMPS);
            assertEquals("TestEvent", SetData.EVENT_NAME);
        });
    }
}
