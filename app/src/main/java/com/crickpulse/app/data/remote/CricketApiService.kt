package com.crickpulse.app.data.remote

import com.crickpulse.app.data.model.FeedDto

/**
 * Implement this with your provider's SDK or an HTTP client. No endpoint is assumed.
 * Never ship a secret API key inside the APK; proxy requests through your own server.
 */
interface CricketApiService {
    suspend fun fetchFeed(): FeedDto
}
