package dev.eduarddragu.anotherreminderapp.domain

/** Something that wants attention now: [count] things at a [place] you're at ([reminder] is the first), or one reminder with a time. */
data class Due(val reminder: Reminder, val place: Place? = null, val count: Int = 1) {
  companion object {
    private const val SOON = 60 * 60_000L

    /** Only arrivals are known, never when you leave: a place counts for two hours, or until its list is done. */
    private const val STAY = 2 * 60 * 60_000L

    /** The places first, the latest arrival on top, then what's late or due within the hour. [arrivedAt]: zero for a place never entered. */
    fun at(now: Long, data: Data, arrivedAt: (Int) -> Long): List<Due> {
      val here =
        data.places
          .filter { now - arrivedAt(it.id) in 0 until STAY }
          .sortedByDescending { arrivedAt(it.id) }
          .mapNotNull { place -> data.reminders.filter { it.placeId == place.id }.let { waiting -> waiting.firstOrNull()?.let { Due(it, place, waiting.size) } } }
      return here + data.reminders.filter { it.at != null && it.at - now <= SOON }.sortedBy { it.at }.map { Due(it) }
    }
  }
}
