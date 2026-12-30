package specs;

import io.restassured.builder.ResponseSpecBuilder;
import io.restassured.specification.ResponseSpecification;
import org.hamcrest.Matchers;

public class ResponseSpecs {
    private ResponseSpecs() {}

    private static ResponseSpecBuilder defaultResponseBuilder() {
        return new ResponseSpecBuilder();
    }

    public static ResponseSpecification entityWasCreated() {
        return defaultResponseBuilder()
                .expectStatusCode(201)
                .build();
    }

    public static ResponseSpecification requestReturnsOK() {
        return defaultResponseBuilder()
                .expectStatusCode(200)
                .build();
    }

    public static ResponseSpecification requestReturnBadRequest(String errorKey, String errorValue) {
        return defaultResponseBuilder()
                .expectStatusCode(400)
                .expectBody(errorKey, Matchers.hasItem(errorValue))
                .build();
    }

    public static ResponseSpecification requestReturnErrorInBody(String errorBody) {
        return defaultResponseBuilder()
                .expectStatusCode(400)
                .expectBody(Matchers.equalTo(errorBody))
                .build();
    }

    public static ResponseSpecification requestReturnForbidden(String errorBody) {
        return defaultResponseBuilder()
                .expectStatusCode(403)
                .expectBody(Matchers.equalTo(errorBody))
                .build();
    }
}
