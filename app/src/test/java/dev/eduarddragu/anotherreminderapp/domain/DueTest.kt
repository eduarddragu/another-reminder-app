package dev.eduarddragu.anotherreminderapp.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class DueTest {
  private val minute = 60_000L
  private val now = 10_000 * minute
  private val shop = Place(1, "Shop")
  private val gym = Place(2, "Gym")

  private fun due(vararg reminders: Reminder, arrivals: Map<Int, Long> = emptyMap()) = Due.at(now, Data(listOf(shop, gym), reminders.toList())) { arrivals[it] ?: 0 }

  @Test
  fun `a place counts for two hours after arriving, with everything waiting there`() {
    val milk = Reminder(3, "Milk", placeId = 1)
    val bread = Reminder(4, "Bread", placeId = 1)
    assertEquals(listOf(Due(milk, shop, 2)), due(milk, bread, arrivals = mapOf(1 to now - 119 * minute)))
    assertEquals(emptyList<Due>(), due(milk, bread, arrivals = mapOf(1 to now - 120 * minute)))
    assertEquals(emptyList<Due>(), due(milk))
    assertEquals(emptyList<Due>(), due(arrivals = mapOf(1 to now)))
  }

  @Test
  fun `a quick one is never due`() {
    val note = Reminder(3, "Something")
    assertEquals(true, note.isNote)
    assertEquals(emptyList<Due>(), due(note, arrivals = mapOf(1 to now)))
    assertEquals(null, Nudges.next(note, now, java.time.ZoneId.of("UTC")))
  }

  @Test
  fun `the latest place comes first, then what's late or due within the hour`() {
    val milk = Reminder(3, "Milk", placeId = 1)
    val towel = Reminder(4, "Towel", placeId = 2)
    val soon = Reminder(5, "Soon", at = now + 60 * minute)
    val late = Reminder(6, "Late", at = now - 5000 * minute, fired = true)
    val later = Reminder(7, "Later", at = now + 61 * minute)
    assertEquals(listOf(towel, milk, late, soon), due(milk, towel, soon, late, later, arrivals = mapOf(1 to now - 30 * minute, 2 to now - minute)).map { it.reminder })
  }
}
