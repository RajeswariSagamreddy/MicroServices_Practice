package com.epam.resourceprocessorservice.cucumber;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.When;
import io.cucumber.spring.CucumberContextConfiguration;
import io.cucumber.java.en.Then;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestTemplate;

import com.epam.resourceprocessor.ResourceProcessorApplication;
import com.epam.resourceprocessor.dto.SongMetaDataDTO;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@CucumberContextConfiguration
@SpringBootTest(classes=ResourceProcessorApplication.class,
webEnvironment = SpringBootTest.WebEnvironment.MOCK)
public class SongServiceDefinitions {

    @MockBean
    private RestTemplate restTemplate;

    private ResponseEntity<?> response;

    @Given("the Resource Service is running")
    public void theResourceServiceIsRunning() {
        assertNotNull(restTemplate, "RestTemplate should be initialized");
    }

    @When("I retrieve the resource with ID {int}")
    public void iRetrieveTheResourceWithID(int id) {
        response = restTemplate.getForEntity("http://localhost:6565/resources/" + id, byte[].class);
    }

    @Then("the response should have a Content-Type of {string}")
    public void theResponseShouldHaveAContentTypeOf(String contentType) {
        assertEquals(contentType, response.getHeaders().getContentType().toString(), "expected Content-Type");
    }

    @Then("the response should have a Content-Disposition of {string}")
    public void theResponseShouldHaveAContentDispositionOf(String contentDisposition) {
        assertEquals(contentDisposition, response.getHeaders().getFirst("Content-Disposition"), "expected Content-Disposition");
    }

    @Then("the response should have a Content-Length of {string}")
    public void theResponseShouldHaveAContentLengthOf(String contentLength) {
        assertEquals(contentLength, response.getHeaders().getFirst("Content-Length"), "expected Content-Length");
    }
    
    @Given("the Song Service is running")
    public void theSongServiceIsRunning() {
        assertNotNull(restTemplate, "RestTemplate should be initialized");
    }
    
    @When("I upload the song metadata with the following details:")
    public void iUploadTheSongMetadataWithTheFollowingDetails(String jsonString) throws JsonMappingException, JsonProcessingException {
    	
    	ObjectMapper objectMapper = new ObjectMapper();
    	SongMetaDataDTO songDTO = objectMapper.readValue(jsonString, SongMetaDataDTO.class);

        response = restTemplate.postForEntity("http://localhost:6566/songs", songDTO, Map.class);
    }

    @SuppressWarnings("unchecked")
	@Then("the response should contain the song ID {int}")
    public void theResponseShouldContainTheSongID(int id) {
        Map<String, Integer> responseBody = (Map<String, Integer>) response.getBody();
        assertNotNull(responseBody, "Response body should not be null");
        assertEquals(id, responseBody.get("id"), "expected song ID");
    }

    @When("I delete the songs with IDs {string}")
    public void iDeleteTheSongsWithIDs(String ids) {
        response = restTemplate.exchange(
                "http://localhost:6566/songs?id=" + ids,
                HttpMethod.DELETE,
                null,
                Map.class
        );
    }

    @SuppressWarnings("unchecked")
	@Then("the response should contain the deleted IDs [{int}, {int}, {int}]")
    public void theResponseShouldContainTheDeletedIDs(List<Integer> deletedIds) {
        Map<String, List<Integer>> responseBody = (Map<String, List<Integer>>) response.getBody();
        assertNotNull(responseBody, "Response body should not be null");
        assertEquals(deletedIds, responseBody.get("ids"), "expected deleted IDs");
    }

    @SuppressWarnings("deprecation")
	@Then("the response should have a status code of {int}")
    public void theResponseShouldHaveAStatusCodeOf(int statusCode) {
        assertEquals(statusCode, response.getStatusCodeValue(), "expected status code");
    }
}