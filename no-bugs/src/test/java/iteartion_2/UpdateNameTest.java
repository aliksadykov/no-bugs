package iteartion_2;

import io.restassured.specification.RequestSpecification;
import models.*;
import models.comparison.ModelAssertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import requests.skeleton.Endpoint;
import requests.skeleton.requesters.CrudRequester;
import requests.skeleton.requesters.ValidatedCrudRequester;
import requests.steps.AdminSteps;
import specs.RequestSpecs;
import specs.ResponseSpecs;

import static testdata.TestData.UPDATE_NAME_ERROR_MESSAGE;
import static testdata.TestData.UPDATE_NAME_SUCCESSFUL_MESSAGE;

public class UpdateNameTest extends BaseTest {
    private RequestSpecification userSpec;
    private int userID;
    static String initialName;

    @BeforeEach
    public void setupAccount() {
        // создание пользователя
        CreateUserRequest userRequest = AdminSteps.createUser();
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

        UpdateNameResponse updateNameResponse = new ValidatedCrudRequester<UpdateNameResponse>
                (userSpec, Endpoint.UPDATE_NAME, ResponseSpecs.requestReturnsOK())
                .update(updateNameRequest);

        softly.assertThat(updateNameResponse.getCustomer().getName()).isEqualTo(updateNameRequest.getName());
        softly.assertThat(updateNameResponse.getMessage()).isEqualTo(UPDATE_NAME_SUCCESSFUL_MESSAGE);

        GetProfileResponse profileResponse = new ValidatedCrudRequester<GetProfileResponse>
                (userSpec, Endpoint.PROFILE, ResponseSpecs.requestReturnsOK())
                .get();

        softly.assertThat(updateNameResponse.getCustomer().getName()).isEqualTo(profileResponse.getName());
        softly.assertThat(updateNameResponse.getCustomer().getId()).isEqualTo(profileResponse.getId());
    }

    @ParameterizedTest
    @ValueSource(strings = {"John-One Doe", "John Doe-First", "1 Doe", "1lex Doe", "John 2", "John 2Doe", "1 2",
            "@lex Doe", "John_One", "John.One"})
    //нельзя применять другие символы кроме букв
    public void userCantUpdateNameWithStringContainsNotLetters(String name) {
        UpdateNameRequest updateNameRequest = UpdateNameRequest.builder()
                .name(name)
                .build();

        GetProfileResponse initialProfile= new ValidatedCrudRequester<GetProfileResponse>
                (userSpec, Endpoint.PROFILE, ResponseSpecs.requestReturnsOK())
                .get();

        new CrudRequester(userSpec, Endpoint.UPDATE_NAME, ResponseSpecs.requestReturnErrorInBody(UPDATE_NAME_ERROR_MESSAGE))
                .update(updateNameRequest);

        GetProfileResponse profileResponse = new ValidatedCrudRequester<GetProfileResponse>
                (userSpec, Endpoint.PROFILE, ResponseSpecs.requestReturnsOK())
                .get();

        ModelAssertions.assertThatModels(initialProfile, profileResponse).match();
    }

    @ParameterizedTest
    @ValueSource(strings = {" John Doe", "John Doe ", " John Doe ", " ", "   ", " Joh", "Doe ", "1 2", "@lex Doe", })
    //Ошибка если есть пробел до/после, или имя состоит пробелов
    public void userCantUpdateNameWithStringContainSpaceNotBetweenWords(String name) {
        UpdateNameRequest updateNameRequest = UpdateNameRequest.builder()
                .name(name)
                .build();

        GetProfileResponse initialProfile= new ValidatedCrudRequester<GetProfileResponse>
                (userSpec, Endpoint.PROFILE, ResponseSpecs.requestReturnsOK())
                .get();

        new CrudRequester(userSpec, Endpoint.UPDATE_NAME, ResponseSpecs.requestReturnErrorInBody(UPDATE_NAME_ERROR_MESSAGE))
                .update(updateNameRequest);

        GetProfileResponse profileResponse = new ValidatedCrudRequester<GetProfileResponse>
                (userSpec, Endpoint.PROFILE, ResponseSpecs.requestReturnsOK())
                .get();

        ModelAssertions.assertThatModels(initialProfile, profileResponse).match();
    }
}
