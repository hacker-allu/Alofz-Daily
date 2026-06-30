import sys
import re

file_path = "app/src/main/java/com/example/ui/AlofzDailyApp.kt"
with open(file_path, "r", encoding="utf-8") as f:
    text = f.read()

# find the CalendarTabContent function definition
start = text.find("@Composable\nfun CalendarTabContent(")

if start == -1:
    print("Could not find start")
    sys.exit(1)

# find the end of the function. It ends right before "@Composable\nfun TaskCalendarRowItem"
end_str = "@Composable\nfun TaskCalendarRowItem("
end = text.find(end_str, start)

if end == -1:
    print("Could not find end")
    sys.exit(1)

new_func = """@Composable
fun CalendarTabContent(
    events: List<Event>,
    tasks: List<Task>,
    selectedDate: String,
    onDateSelect: (String) -> Unit,
    onAddClick: () -> Unit,
    onDeleteEvent: (Event) -> Unit,
    onToggleTask: (Task) -> Unit,
    onAddScheduleAtHour: (Int) -> Unit = {},
    onEditEvent: (Event) -> Unit = {}
) {
    val listState = rememberLazyListState()
    
    // Generate dates: 30 days before today to 60 days after
    val dateList = remember {
        val list = mutableListOf<Calendar>()
        val today = Calendar.getInstance()
        today.add(Calendar.DAY_OF_YEAR, -30)
        for (i in 0..90) {
            val c = Calendar.getInstance()
            c.time = today.time
            c.add(Calendar.DAY_OF_YEAR, i)
            list.add(c)
        }
        list
    }
    
    val todayStr = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    
    // We want it to be initially scrolled to today.
    LaunchedEffect(Unit) {
        val targetDateStr = if (selectedDate.isNotEmpty() && selectedDate != todayStr) selectedDate else todayStr
        if (selectedDate.isEmpty() || selectedDate != todayStr) {
            onDateSelect(todayStr)
        }
        val idx = dateList.indexOfFirst {
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(it.time) == targetDateStr
        }
        if (idx != -1) {
            val targetIdx = (idx - 2).coerceAtLeast(0)
            listState.scrollToItem(targetIdx)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        // App Bar / Header
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp, start = 16.dp, end = 16.dp, top = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Calendar",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Black,
                        color = ArtistPlum
                    )
                )
                val friendlyHeaderLabel = remember(selectedDate) {
                    try {
                        val inputFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                        val dateObj = inputFmt.parse(selectedDate)
                        SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).format(dateObj!!)
                    } catch (e: Exception) { selectedDate }
                }

                Text(
                    text = friendlyHeaderLabel,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = ArtistSlate, fontWeight = FontWeight.Bold
                    )
                )
            }

            Button(
                onClick = onAddClick,
                colors = ButtonDefaults.buttonColors(containerColor = ArtistPlum, contentColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Event", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("New", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Horizontal Scrollable Dates Strip
        LazyRow(
            state = listState,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(dateList) { dayCal ->
                val dayName = SimpleDateFormat("EEE", Locale.getDefault()).format(dayCal.time)
                val dayNum = dayCal.get(Calendar.DAY_OF_MONTH)
                val dateStrLocal = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(dayCal.time)
                
                val isSelected = selectedDate == dateStrLocal
                val isToday = todayStr == dateStrLocal
                val hasEvents = events.any { it.eventDate == dateStrLocal }

                val bgColor = if (isSelected) ArtistPlum else Color.Transparent
                val contentColor = if (isSelected) Color.White else ArtistInk
                val borderColor = if (isToday && !isSelected) ArtistPlum else Color.Transparent

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(bgColor)
                        .border(1.5.dp, borderColor, RoundedCornerShape(16.dp))
                        .clickable { onDateSelect(dateStrLocal) }
                        .padding(vertical = 12.dp)
                ) {
                    Text(
                        text = dayName.uppercase(),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isSelected) Color.White.copy(alpha = 0.8f) else ArtistSlate
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = dayNum.toString(),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = contentColor
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(if (hasEvents) (if (isSelected) Color.White else ArtistPink) else Color.Transparent)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        
        val selectedDayEvents = events.filter { it.eventDate == selectedDate }
        val selectedDayTasks = tasks.filter { !it.isHabit && it.dueDate == selectedDate }

        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).verticalScroll(rememberScrollState())) {
            for (hour in 0..23) {
                val ampmLabel = if (hour == 0) "12 AM" else if (hour < 12) "$hour AM" else if (hour == 12) "12 PM" else "${hour - 12} PM"

                val isCurrentHour = remember(hour) {
                    val currentCal = Calendar.getInstance()
                    val currentHour24 = currentCal.get(Calendar.HOUR_OF_DAY)
                    val currentDateStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(currentCal.time)
                    selectedDate == currentDateStr && hour == currentHour24
                }

                Row(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                    Text(
                        text = ampmLabel,
                        fontSize = 11.sp,
                        fontWeight = if (isCurrentHour) FontWeight.Black else FontWeight.Bold,
                        color = if (isCurrentHour) ArtistPlum else ArtistSlate,
                        modifier = Modifier.width(48.dp).padding(top = 8.dp)
                    )
                    Box(modifier = Modifier.weight(1f).clickable { onAddScheduleAtHour(hour) }) {
                        HorizontalDivider(color = if (isCurrentHour) ArtistPlum.copy(alpha = 0.5f) else ArtistBorder, modifier = Modifier.padding(top = 14.dp))
                        
                        Column {
                            Spacer(modifier = Modifier.height(18.dp))
                            
                            val eventsInHour = selectedDayEvents.filter { 
                                try {
                                    val timeStr = it.timeText
                                    val fmt = SimpleDateFormat("hh:mm a", Locale.US)
                                    val d = fmt.parse(timeStr)
                                    val c = Calendar.getInstance()
                                    c.time = d
                                    c.get(Calendar.HOUR_OF_DAY) == hour
                                } catch (e: Exception) { false }
                            }
                            eventsInHour.forEach { ev ->
                                EventRowItem(ev, onDeleteEvent, onEditEvent)
                                Spacer(modifier = Modifier.height(4.dp))
                            }
                            
                            val tasksInHour = selectedDayTasks.filter {
                                try {
                                    val timeStr = it.dueTime
                                    if (timeStr.isEmpty()) false else {
                                        val fmt = SimpleDateFormat("hh:mm a", Locale.US)
                                        val d = fmt.parse(timeStr)
                                        val c = Calendar.getInstance()
                                        c.time = d
                                        c.get(Calendar.HOUR_OF_DAY) == hour
                                    }
                                } catch (e: Exception) { false }
                            }
                            tasksInHour.forEach { task ->
                                TaskCalendarRowItem(task, onToggleTask, showDueDate = false)
                                Spacer(modifier = Modifier.height(4.dp))
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(100.dp))
        }
    }
}
"""

new_text = text[:start] + new_func + text[end:]

with open(file_path, "w", encoding="utf-8") as f:
    f.write(new_text)

print("Replaced!")
