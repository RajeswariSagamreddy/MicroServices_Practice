import org.springframework.cloud.contract.spec.Contract

Contract.make {
    description "Should delete song resources and return the list of deleted IDs"

    request {
        method 'DELETE'
        url '/songs/1,2,3' 
    }
    response {
        status 200
        headers {
            contentType(applicationJson())
        }
        body(
            "ids": [1, 2, 3] 
        )
    }
}