package com.rs.game.player.client;
import java.time.LocalDate;
import org.junit.Test;
import static org.junit.Assert.*;
public class Native950CalendarUiTest {
 @Test public void epochAndLeapDay(){assertEquals(0,Native950CalendarUi.runeDay(LocalDate.of(2002,2,27)));assertEquals(731,Native950CalendarUi.runeDay(LocalDate.of(2004,2,28)));assertEquals(732,Native950CalendarUi.runeDay(LocalDate.of(2004,2,29)));}
 @Test public void weekStartsMondayAcrossYearBoundary(){LocalDate monday=LocalDate.of(2025,12,29);for(int offset=0;offset<7;offset++)assertEquals(Native950CalendarUi.runeDay(monday),Native950CalendarUi.weekStart(monday.plusDays(offset)));}
 @Test public void currentWeekMatchesNativeModulo(){for(int day=0;day<12000;day++){LocalDate date=LocalDate.of(2002,2,27).plusDays(day);assertEquals(day-((day%7+2)%7),Native950CalendarUi.weekStart(date));}}
}
