import org.springframework.cloud.contract.spec.Contract

Contract.make {
    description "Get resource id from resource service"
    request {
        method 'GET'
        url '/resources/1'
    }
    response {
        status 200
        headers {
            header('Content-Type', 'application/octet-stream') 
            header('Content-Disposition', 'attachment; filename=test.mp3')
            header('Content-Length', '189815')
        }
        body(fileAsBytes('test.mp3'))
    }
}