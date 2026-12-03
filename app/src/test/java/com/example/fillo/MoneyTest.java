package com.example.fillo;

import static org.junit.Assert.assertEquals;

import com.example.fillo.data.Money;

import org.junit.Test;

public class MoneyTest {

    @Test
    public void parsesWholeAndDecimalAmounts() {
        assertEquals(4500, Money.parse("45"));
        assertEquals(4550, Money.parse("45.5"));
        assertEquals(4550, Money.parse("45,5"));
        assertEquals(124000, Money.parse("1,240"));
        assertEquals(124050, Money.parse("1,240.50"));
        assertEquals(1234, Money.parse(" ₪12.34 "));
    }

    @Test
    public void rejectsInvalidAmounts() {
        assertEquals(-1, Money.parse(""));
        assertEquals(-1, Money.parse("abc"));
        assertEquals(-1, Money.parse("-5"));
        assertEquals(-1, Money.parse(null));
    }

    @Test
    public void formatsWithShekelSign() {
        assertEquals("₪1,240", Money.format(124000));
        assertEquals("₪1,240.5", Money.format(124050));
        assertEquals("₪20", Money.format(2000));
        assertEquals("1240.5", Money.plain(124050));
    }
}
