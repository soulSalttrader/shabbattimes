# Date & Time Handling

## Core Principles

To ensure accuracy and avoid parsing issues, the following principles are followed

- All DTO fields (strings) are immediately converted into LocalDate and LocalTime domain objects.
- Calculations (± minutes) are performed only on strongly typed data.
- Formatting back to strings happens only at UI-binding time.

```kotlin
object DateTimeFormatters {
    const val TIME_24H = "HH:mm"
    const val TIME_12H = "h:mm a"
}
```

## Utility extensions

These utilities simplify common temporal operations, such as finding the next occurrence of a specific `DayOfWeek` or formatting dates for API consumption.

```kotlin
fun LocalDate.nextOrTodayDayOfWeek(target: DayOfWeek): LocalDate {
    val candidate = this.with(target)

    return when {
        candidate.isBefore(this) -> candidate.plusWeeks(1)
        else                     -> candidate
    }
}
```

```kotlin
fun upcomingFriday(): LocalDate = now().nextOrTodayDayOfWeek(DayOfWeek.FRIDAY)
fun upcomingSaturday(): LocalDate = now().nextOrTodayDayOfWeek(DayOfWeek.SATURDAY)
```
