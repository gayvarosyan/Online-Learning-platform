package com.learnhub.enrollmentservice.assistant;

import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
class MaterialDownloader {

    private final RestClient restClient = RestClient.create();

    byte[] download(String url) {
        return restClient.get().uri(url).retrieve().body(byte[].class);
    }
}
