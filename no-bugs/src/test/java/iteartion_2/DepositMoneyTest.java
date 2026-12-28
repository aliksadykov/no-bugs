package iteartion_2;

import models.comparison.ModelAssertions;
import requests.skeleton.Endpoint;
import requests.skeleton.requesters.CrudRequester;
import requests.skeleton.requesters.ValidatedCrudRequester;
import requests.steps.AdminSteps;
import requests.steps.UserSteps;
import io.restassured.specification.RequestSpecification;
import iteartion_1.BaseTest;
import models.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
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
        // создание пользователя
        CreateUserRequest userRequest = AdminSteps.createUser();
        userSpec = RequestSpecs.authAsUser(userRequest.getUsername(), userRequest.getPassword());
        // создание счета
        CreateAccountsResponse accountResponse = UserSteps.createAccount(userSpec);
        id = accountResponse.getId();
        initialBalance = accountResponse.getBalance();
    }

    @ParameterizedTest
    @ValueSource(floats = {TestData.VALID_MIN_SUM, 4999.99f, TestData.MAX_DEPOSIT_SUM})
    public void userCanDepositMoneyOnHisOwnAccount(float balance) {
        DepositMoneyRequest depositMoneyRequest = DepositMoneyRequest.builder()
                .id(id)
                .balance(balance)
                .build();
        // пополнение счета на валидную сумму до 5000.00
        DepositMoneyResponse depositMoneyResponse = new ValidatedCrudRequester<DepositMoneyResponse>
                (userSpec, Endpoint.DEPOSIT, ResponseSpecs.requestReturnsOK())
                .post(depositMoneyRequest);

        ModelAssertions.assertThatModels(depositMoneyRequest, depositMoneyResponse).match();

        softly.assertThat(depositMoneyResponse.getBalance()).isEqualTo(initialBalance + balance);

        List<GetAccountsResponse> accounts = new ValidatedCrudRequester<GetAccountsResponse>
                (userSpec, Endpoint.CUSTOMER_ACCOUNTS, ResponseSpecs.requestReturnsOK())
                .getList();

        GetAccountsResponse account = accounts.stream()
                .filter(a -> a.getId() == id)
                .findFirst()
                .orElseThrow();

        softly.assertThat(account.getBalance()).isEqualTo(initialBalance + balance);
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
        new CrudRequester(userSpec, Endpoint.DEPOSIT, ResponseSpecs.requestReturnErrorInBody(errorBody))
                .post(depositMoneyRequest);

        List<GetAccountsResponse> accounts = new ValidatedCrudRequester<GetAccountsResponse>
                (userSpec, Endpoint.CUSTOMER_ACCOUNTS, ResponseSpecs.requestReturnsOK())
                .getList();

        GetAccountsResponse account = accounts.stream()
                .filter(a -> a.getId() == id)
                .findFirst()
                .orElseThrow();

        softly.assertThat(account.getBalance()).isEqualTo(initialBalance);
    }

    @Test
    public void userCantDepositToNonExistingAccount() {
        // пополнение не существующего счета
        DepositMoneyRequest depositMoneyRequest = DepositMoneyRequest.builder()
                .id(NON_EXISTING_ACCOUNT)
                .balance(TestData.DEFAULT_SUM)
                .build();

        new CrudRequester(userSpec, Endpoint.DEPOSIT, ResponseSpecs.requestReturnForbidden(TestData.UNAUTHORIZED_ACCESS_ERROR))
                .post(depositMoneyRequest);

        List<GetAccountsResponse> accounts =
                new ValidatedCrudRequester<GetAccountsResponse>
                        (userSpec, Endpoint.CUSTOMER_ACCOUNTS, ResponseSpecs.requestReturnsOK())
                        .getList();

        // Проверяем, что несуществующего счёта нет
        softly.assertThat(accounts.stream()
                        .map(GetAccountsResponse::getId)
                        .toList())
                .doesNotContain(NON_EXISTING_ACCOUNT);

        // Проверяем, что баланс существующего счёта не изменился
        GetAccountsResponse account = accounts.stream()
                .filter(a -> a.getId() == id)
                .findFirst()
                .orElseThrow();

        softly.assertThat(account.getBalance()).isEqualTo(initialBalance);

    }
}
