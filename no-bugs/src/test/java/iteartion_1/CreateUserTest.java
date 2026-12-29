package iteartion_1;

import models.GetUsersResponse;
import testdata.RandomModelGenerator;
import models.CreateUserRequest;
import models.CreateUserResponse;
import models.comparison.ModelAssertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import requests.skeleton.Endpoint;
import requests.skeleton.requesters.CrudRequester;
import requests.skeleton.requesters.ValidatedCrudRequester;
import specs.RequestSpecs;
import specs.ResponseSpecs;

import java.util.List;
import java.util.stream.Stream;

public class CreateUserTest extends BaseTest {

    @Test
    public void adminCanCreateUserWithCorrectData() {

        CreateUserRequest createUserRequest =
                RandomModelGenerator.generate(CreateUserRequest.class);

       CreateUserResponse createUserResponse = new ValidatedCrudRequester<CreateUserResponse>
               (RequestSpecs.adminSpec(), Endpoint.ADMIN_USER, ResponseSpecs.entityWasCreated())
                .post(createUserRequest);

       ModelAssertions.assertThatModels(createUserRequest, createUserResponse).match();
    }

    public static Stream<Arguments> userInvalidData() {
        return Stream.of(
                // username field validation
                Arguments.of("   ", "Password33$", "USER", "username", "Username cannot be blank"),
                Arguments.of("ab", "Password33$", "USER", "username", "Username must be between 3 and 15 characters"),
                Arguments.of("abc$", "Password33$", "USER", "username", "Username must contain only letters, digits, dashes, underscores, and dots"),
                Arguments.of("abc%", "Password33$", "USER", "username", "Username must contain only letters, digits, dashes, underscores, and dots")
        );

    }

    @MethodSource("userInvalidData")
    @ParameterizedTest
    public void adminCanNotCreateUserWithInvalidData(String username, String password, String role, String errorKey, String errorValue) {
        CreateUserRequest createUserRequest = CreateUserRequest.builder()
                .username(username)
                .password(password)
                .role(role)
                .build();

        new CrudRequester(RequestSpecs.adminSpec(),Endpoint.ADMIN_USER,
                ResponseSpecs.requestReturnBadRequest(errorKey, errorValue))
                .post(createUserRequest);

        List<GetUsersResponse> users = new ValidatedCrudRequester<GetUsersResponse>(
                RequestSpecs.adminSpec(), Endpoint.ADMIN_USERS, ResponseSpecs.requestReturnsOK())
                .getList();

        softly.assertThat(users)
                .extracting(GetUsersResponse::getUsername)
                .doesNotContain(username);
    }
}
