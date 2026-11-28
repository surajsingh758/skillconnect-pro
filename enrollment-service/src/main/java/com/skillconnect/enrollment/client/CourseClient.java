package com.skillconnect.enrollment.client;

import com.skillconnect.enrollment.exception.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Calls course-service over REST to verify that a course exists and to read its fee. */
@Component
public class CourseClient {

    private final RestClient restClient;

    public CourseClient(@Value("${course-service.url}") String baseUrl) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000);
        factory.setReadTimeout(3000);
        this.restClient = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
    }

    public CourseDto getCourse(Long courseId) {
        try {
            return restClient.get()
                    .uri("/api/courses/{id}", courseId)
                    .retrieve()
                    .body(CourseDto.class);
        } catch (HttpClientErrorException.NotFound ex) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Course not found with id " + courseId);
        } catch (RestClientException ex) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Course service is unavailable, please try again later");
        }
    }
}
