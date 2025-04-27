import org.springframework.cloud.contract.spec.Contract

Contract.make {
    description "Post song meta data to song service"
    request {
        method 'POST'
        url '/songs'
        headers {
            contentType(applicationJson())
        }
        body(
			"id":1,
			"name":"test song",
			"artist":"test artist",
			"album":"test album",
			"year":"2024",
			"duration":"03:45"
		)
    }
    response {
        status 200
        headers {
            contentType(applicationJson())
        }
        body(
			"id":1
		)
    }
}