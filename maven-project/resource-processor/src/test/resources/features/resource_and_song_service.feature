Feature: Resource Service and Song Service Integration

  Scenario: Retrieve a resource by ID
    Given the Resource Service is running
	   When I retrieve the resource with ID 1
	   Then the response should have a Content-Type of "application/octet-stream"
	   And the response should have a Content-Disposition of "attachment; filename=test.mp3"
	   And the response should have a Content-Length of "189815"

  Scenario: Upload song metadata to the Song Service
    Given the Song Service is running
     When I upload the song metadata with the following details:
      """
      {
        "id": 1,
        "name": "test song",
        "album": "test album",
        "artist": "test artist",
        "year": "2024",
        "duration": "03:45"
      }
      """
     Then the response should have a status code of 200
     And the response should contain the song ID 1

  Scenario: Delete songs by ID
    Given the Song Service is running
     When I delete the songs with IDs "1,2,3"
     Then the response should have a status code of 200
     And the response should contain the deleted IDs [1, 2, 3]