package com.xanfiend.tftoverlay;

import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import java.util.List;
import org.junit.Test;

public class HuntLogicTest {
    private static List<String> shop(String... n){ return Arrays.asList(n); }

    @Test public void twoCopiesBothBoughtCountTwice(){
        assertEquals(2, HuntLogic.bought(shop("Jhin","Jhin","Vex"), shop("Vex"), "Jhin", 2));
    }
    @Test public void onlyOneOfTwoAffordedCountsOnce(){
        assertEquals(1, HuntLogic.bought(shop("Jhin","Jhin","Vex"), shop("Jhin","Vex"), "Jhin", 2));
    }
    @Test public void unaffordableCountsZero(){
        assertEquals(0, HuntLogic.bought(shop("Jhin","Vex"), shop("Jhin","Vex"), "Jhin", 1));
    }
    @Test public void rerollInTheWaitIsNotABuy(){
        assertEquals(-1, HuntLogic.bought(shop("Jhin","Vex","Corki"), shop("Samira","Ashe","Lux"), "Jhin", 1));
    }
    @Test public void oneStrayOcrNameIsNotAReroll(){
        assertEquals(1, HuntLogic.bought(shop("Jhin","Vex"), shop("Vex","Lux"), "Jhin", 1));
    }
    @Test public void neverCountsMoreThanTaps(){
        assertEquals(1, HuntLogic.bought(shop("Jhin","Jhin"), shop(), "Jhin", 1));
    }
}
