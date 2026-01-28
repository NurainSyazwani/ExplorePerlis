package com.example.exploreperlis2.network;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.POST;

public interface ApiService {

    @POST("/api/location")
    Call<Void> sendLocation(@Body LocationData locationData);
}
