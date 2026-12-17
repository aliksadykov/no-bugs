package iteartion_2;

import io.restassured.specification.RequestSpecification;
import models.CreateUserRequest;
import models.UpdateNameRequest;
import models.UpdateNameResponse;
import models.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import requests.*;
import specs.RequestSpecs;
import specs.ResponseSpecs;
import testdata.RandomData;

import static testdata.TestData.UPDATE_NAME_ERROR_MESSAGE;
import static testdata.TestData.UPDATE_NAME_SUCCESSFUL_MESSAGE;

public class UpdateNameTest extends BaseTest {
    private RequestSpecification userSpec;
    private int userID;
    static String initialName;

    @BeforeEach
    public void setupAccount() {
        CreateUserRequest userRequest = CreateUserRequest.builder()
                .username(RandomData.getUserName())
                .password(RandomData.getUserPassword())
                .role(UserRole.USER.toString())
                .build();

        // создание пользователя
        userID = new AdminCreateUserRequester(
                RequestSpecs.adminSpec(),
                ResponseSpecs.entityWasCreated())
                .post(userRequest)
                .extract()
                .path("id");

        userSpec = RequestSpecs.authAsUser(userRequest.getUsername(), userRequest.getPassword());
    }

    @ParameterizedTest
    @ValueSource(strings = {"John Doe", "J Doe", "John D", "J D"})
    // Валидное имя, два слова разделенных пробелом, оба слова в несколько букв, одно слово в 1 символ
    // второе слово в 1 символ, оба слова в 1 символ
    public void userCanUpdateNameWithValidString(String name) {
        UpdateNameRequest updateNameRequest = UpdateNameRequest.builder()
                .name(name)
                .build();

        UpdateNameResponse updateNameResponse = new UpdateNameRequester(userSpec, ResponseSpecs.requestReturnsOK())
                .post(updateNameRequest)
                .extract()
                .as(UpdateNameResponse.class);

        softly.assertThat(updateNameResponse.getCustomer().getName()).isEqualTo(name);
        softly.assertThat(updateNameResponse.getMessage()).isEqualTo(UPDATE_NAME_SUCCESSFUL_MESSAGE);

        var profileResponse = new GetProfileRequester(userSpec, ResponseSpecs.requestReturnsOK())
                .post(null)
                .extract();

        softly.assertThat((String) profileResponse.path("name")).isEqualTo(name);
        softly.assertThat((int) profileResponse.path("id")).isEqualTo(userID);
    }

    @ParameterizedTest
    @ValueSource(strings = {"John-One Doe", "John Doe-First", "1 Doe", "1lex Doe", "John 2", "John 2Doe", "1 2",
            "@lex Doe", "John_One", "John.One"})
    //нельзя применять другие символы кроме букв
    public void userCantUpdateNameWithStringContainsNotLetters(String name) {
        UpdateNameRequest updateNameRequest = UpdateNameRequest.builder()
                .name(name)
                .build();

        initialName = new GetProfileRequester(userSpec, ResponseSpecs.requestReturnsOK())
                .post(null)
                .extract()
                .path("name");

        new UpdateNameRequester(userSpec, ResponseSpecs.requestReturnErrorInBody(UPDATE_NAME_ERROR_MESSAGE))
                .post(updateNameRequest);

        var profileResponse = new GetProfileRequester(userSpec, ResponseSpecs.requestReturnsOK())
                .post(null)
                .extract();

        softly.assertThat((String) profileResponse.path("name")).isEqualTo(initialName);
        softly.assertThat((int) profileResponse.path("id")).isEqualTo(userID);
    }

    @ParameterizedTest
    @ValueSource(strings = {" John Doe", "John Doe ", " John Doe ", " ", "   ", " Joh", "Doe ", "1 2", "@lex Doe", })
    //Ошибка если есть пробел до/после, или имя состоит пробелов
    public void userCantUpdateNameWithStringContainSpaceNotBetweenWords(String name) {
        UpdateNameRequest updateNameRequest = UpdateNameRequest.builder()
            .name(name)
            .build();

        initialName = new GetProfileRequester(userSpec, ResponseSpecs.requestReturnsOK())
                .post(null)
                .extract()
                .path("name");

        new UpdateNameRequester(userSpec, ResponseSpecs.requestReturnErrorInBody(UPDATE_NAME_ERROR_MESSAGE))
                .post(updateNameRequest);

        var profileResponse = new GetProfileRequester(userSpec, ResponseSpecs.requestReturnsOK())
                .post(null)
                .extract();

        softly.assertThat((String) profileResponse.path("name")).isEqualTo(initialName);
        softly.assertThat((int) profileResponse.path("id")).isEqualTo(userID);
    }
}
