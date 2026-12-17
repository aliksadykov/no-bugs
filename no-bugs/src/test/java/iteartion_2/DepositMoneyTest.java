package iteartion_2;

import testdata.RandomData;
import io.restassured.specification.RequestSpecification;
import iteartion_1.BaseTest;
import models.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import requests.AdminCreateUserRequester;
import requests.CreateAccountRequester;
import requests.DepositMoneyRequester;
import requests.GetAccountsRequester;
import specs.RequestSpecs;
import specs.ResponseSpecs;
import testdata.TestData;

import java.util.List;
import java.util.stream.Stream;

import static testdata.TestData.NON_EXISTING_ACCOUNT;

public class DepositMoneyTest extends BaseTest {
    private int id;
    private RequestSpecification userSpec;
    private float initialBalance;

    @BeforeEach
    public void setupAccount() {
        CreateUserRequest userRequest = CreateUserRequest.builder()
                .username(RandomData.getUserName())
                .password(RandomData.getUserPassword())
                .role(UserRole.USER.toString())
                .build();

        // создание пользователя
        new AdminCreateUserRequester(
                RequestSpecs.adminSpec(),
                ResponseSpecs.entityWasCreated())
                .post(userRequest);

        userSpec = RequestSpecs.authAsUser(userRequest.getUsername(), userRequest.getPassword());
        // создание счета
        id = new CreateAccountRequester(userSpec, ResponseSpecs.entityWasCreated())
                .post(null)
                .extract()
                .path("id");

        initialBalance = new GetAccountsRequester(userSpec, ResponseSpecs.requestReturnsOK())
                .post(null)
                .extract()
                .path("find { it.id == " + id + " }.balance");
    }

    @ParameterizedTest
    @ValueSource(floats = {TestData.VALID_MIN_SUM, 4999.99f, TestData.MAX_DEPOSIT_SUM})
    public void userCanDepositMoneyOnHisOwnAccount(float balance) {
        DepositMoneyRequest depositMoneyRequest = DepositMoneyRequest.builder()
                .id(id)
                .balance(balance)
                .build();
        // пополнение счета на валидную сумму до 5000.00
        DepositMoneyResponse depositMoneyResponse = new DepositMoneyRequester(userSpec, ResponseSpecs.requestReturnsOK())
                .post(depositMoneyRequest)
                .extract()
                .as(DepositMoneyResponse.class);

        softly.assertThat(depositMoneyRequest.getId()).isEqualTo(depositMoneyResponse.getId());
        softly.assertThat(depositMoneyResponse.getBalance()).isEqualTo(initialBalance + balance);

        var accountResponse = new GetAccountsRequester(userSpec, ResponseSpecs.requestReturnsOK())
                .post(null)
                .extract();

        softly.assertThat((Float) accountResponse.path("find { it.id == " + id + " }.balance"))
                .isEqualTo(initialBalance + balance);
    }

    public static Stream<Arguments> userInvalidDepositData() {
        return Stream.of(
                Arguments.of(TestData.ZERO_SUM, TestData.DEPOSIT_LESS_MIN_SUM_ERROR),
                Arguments.of(TestData.NEGATIVE_SUM, TestData.DEPOSIT_LESS_MIN_SUM_ERROR),
                Arguments.of(5000.01f, TestData.DEPOSIT_EXCEED_MAX_SUM_ERROR)
        );
    }

    @MethodSource("userInvalidDepositData")
    @ParameterizedTest
    public void userCantDepositInvalidSum(float balance, String errorBody) {

        DepositMoneyRequest depositMoneyRequest = DepositMoneyRequest.builder()
                .id(id)
                .balance(balance)
                .build();
        // пополнение счета на не валидную сумму больше 5000.00 и меньше 0.01
        new DepositMoneyRequester(userSpec, ResponseSpecs.requestReturnErrorInBody(errorBody))
                .post(depositMoneyRequest);

        var accountResponse = new GetAccountsRequester(
                userSpec,
                ResponseSpecs.requestReturnsOK())
                .post(null)
                .extract();

        softly.assertThat((Float) accountResponse.path("find { it.id == " + id + " }.balance"))
                .isEqualTo(initialBalance);
    }

    @Test
    public void userCantDepositToNonExistingAccount() {
        // пополнение не существующего счета
            DepositMoneyRequest depositMoneyRequest = DepositMoneyRequest.builder()
                    .id(NON_EXISTING_ACCOUNT)
                    .balance(TestData.DEFAULT_SUM)
                    .build();

            new DepositMoneyRequester(userSpec, ResponseSpecs.requestReturnForbidden(TestData.UNAUTHORIZED_ACCESS_ERROR))
                    .post(depositMoneyRequest);

        var accountResponse = new GetAccountsRequester(userSpec, ResponseSpecs.requestReturnsOK())
                .post(null)
                .extract();

        softly.assertThat((List<Integer>) accountResponse.path("id"))
                .doesNotContain(NON_EXISTING_ACCOUNT);

        softly.assertThat((Float) accountResponse.path("find { it.id == " + id + " }.balance"))
                .isEqualTo(initialBalance);

    }
}
