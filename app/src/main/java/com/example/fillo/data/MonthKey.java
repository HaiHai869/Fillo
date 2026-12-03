package com.example.fillo.data;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

/** A calendar month (year + 0-based month). Immutable. */
public final class MonthKey {
    public final int year;
    public final int month;

    public MonthKey(int year, int month) {
        this.year = year;
        this.month = month;
    }

    public static MonthKey now() {
        return of(System.currentTimeMillis());
    }

    public static MonthKey of(long time) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(time);
        return new MonthKey(c.get(Calendar.YEAR), c.get(Calendar.MONTH));
    }

    public MonthKey plus(int months) {
        Calendar c = startCalendar();
        c.add(Calendar.MONTH, months);
        return new MonthKey(c.get(Calendar.YEAR), c.get(Calendar.MONTH));
    }

    public boolean contains(long time) {
        return equals(of(time));
    }

    public boolean isCurrent() {
        return equals(now());
    }

    public boolean isAfter(MonthKey other) {
        return year > other.year || (year == other.year && month > other.month);
    }

    /** Stable id used for per-month preference keys, e.g. 202611. */
    public int id() {
        return year * 100 + month + 1;
    }

    /** "November" */
    public String monthName() {
        return new SimpleDateFormat("LLLL", Locale.getDefault()).format(startCalendar().getTime());
    }

    /** "November 2026" */
    public String title() {
        return new SimpleDateFormat("LLLL yyyy", Locale.getDefault()).format(startCalendar().getTime());
    }

    /** Days left in this month counting today; 0 if the month is over, full length if in the future. */
    public int daysLeftIncludingToday() {
        Calendar today = Calendar.getInstance();
        MonthKey current = of(today.getTimeInMillis());
        int length = startCalendar().getActualMaximum(Calendar.DAY_OF_MONTH);
        if (equals(current)) return length - today.get(Calendar.DAY_OF_MONTH) + 1;
        return isAfter(current) ? length : 0;
    }

    /** A sensible default time for a new expense logged while viewing this month. */
    public long defaultExpenseTime() {
        if (isCurrent()) return System.currentTimeMillis();
        Calendar c = startCalendar();
        c.set(Calendar.DAY_OF_MONTH, c.getActualMaximum(Calendar.DAY_OF_MONTH));
        c.set(Calendar.HOUR_OF_DAY, 12);
        return c.getTimeInMillis();
    }

    private Calendar startCalendar() {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(year, month, 1, 0, 0, 0);
        return c;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof MonthKey)) return false;
        MonthKey m = (MonthKey) o;
        return year == m.year && month == m.month;
    }

    @Override
    public int hashCode() {
        return id();
    }
}
