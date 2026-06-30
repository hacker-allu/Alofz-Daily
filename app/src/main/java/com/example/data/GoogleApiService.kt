package com.example.data

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

// Models for Calendar API
data class GoogleCalendarEvent(
    val id: String? = null,
    val summary: String? = null,
    val description: String? = null,
    val start: EventDateTime? = null,
    val end: EventDateTime? = null,
    val location: String? = null
)

data class EventDateTime(
    val dateTime: String? = null, // RFC3339 format
    val date: String? = null,
    val timeZone: String? = null
)

data class GoogleCalendarEventsResponse(
    val items: List<GoogleCalendarEvent>? = null
)

// Models for Tasks API
data class GoogleTaskList(
    val id: String? = null,
    val title: String? = null
)

data class GoogleTaskListsResponse(
    val items: List<GoogleTaskList>? = null
)

data class GoogleTask(
    val id: String? = null,
    val title: String? = null,
    val notes: String? = null,
    val due: String? = null, // RFC3339
    val status: String? = null // "needsAction" or "completed"
)

data class GoogleTasksResponse(
    val items: List<GoogleTask>? = null
)

interface GoogleApiService {
    // Calendar
    @GET("calendar/v3/calendars/primary/events")
    suspend fun getEvents(
        @Header("Authorization") authHeader: String,
        @Query("timeMin") timeMin: String? = null,
        @Query("maxResults") maxResults: Int = 50,
        @Query("singleEvents") singleEvents: Boolean = true,
        @Query("orderBy") orderBy: String = "startTime"
    ): GoogleCalendarEventsResponse

    @POST("calendar/v3/calendars/primary/events")
    suspend fun createEvent(
        @Header("Authorization") authHeader: String,
        @Body event: GoogleCalendarEvent
    ): GoogleCalendarEvent

    // Tasks
    @GET("tasks/v1/users/@me/lists")
    suspend fun getTaskLists(
        @Header("Authorization") authHeader: String
    ): GoogleTaskListsResponse

    @GET("tasks/v1/lists/{tasklist}/tasks")
    suspend fun getTasks(
        @Header("Authorization") authHeader: String,
        @Path("tasklist") taskListId: String,
        @Query("showCompleted") showCompleted: Boolean = true
    ): GoogleTasksResponse

    @POST("tasks/v1/lists/{tasklist}/tasks")
    suspend fun createTask(
        @Header("Authorization") authHeader: String,
        @Path("tasklist") taskListId: String,
        @Body task: GoogleTask
    ): GoogleTask
}
