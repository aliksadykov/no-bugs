package iteartion_2;

import models.comparison.ModelAssertions;
import requests.skeleton.Endpoint;
import requests.skeleton.requesters.CrudRequester;
import requests.skeleton.requesters.ValidatedCrudRequester;
import requests.steps.AdminSteps;
import requests.steps.UserSteps;
import io.restassured.specification.RequestSpecification;
import models.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import specs.RequestSpecs;
import specs.ResponseSpecs;

import java.util.List;

import static testdata.TestData.*;

public class TransferMoneyTest extends BaseTest {
    private RequestSpecification userSpec;
    private int senderAccountId;
    private int receiverAccountId;
    private float currentBalance;

    private double getAccountBalance(int accountId) {
        return new ValidatedCrudRequester<GetAccountsResponse>
                (userSpec, Endpoint.CUSTOMER_ACCOUNTS, ResponseSpecs.requestReturnsOK())
                .getList()
                .stream()
                .filter(account -> account.getId() == accountId)
                .findFirst()
                .orElseThrow()
                .getBalance();
    }

    @BeforeEach
    public void setupAccount() {
        // создание пользователя
        CreateUserRequest userRequest = AdminSteps.createUser();
        userSpec = RequestSpecs.authAsUser(userRequest.getUsername(), userRequest.getPassword());

        // создание первого счета
        CreateAccountsResponse account1Response = UserSteps.createAccount(userSpec);
        senderAccountId = account1Response.getId();

        // создание второго счета
        CreateAccountsResponse account2Response = UserSteps.createAccount(userSpec);
        receiverAccountId = account2Response.getId();
    }

    @ParameterizedTest
    @ValueSource(floats = {VALID_MIN_SUM, MAX_TRANSFER_SUM})
    // успешный перевод денег суммы от 0.01 до 10 000.00
    public void userCanTransferMoneyOnHisOwnAccountWithValidSum(float amount) {
        TransferMoneyRequest transferMoneyRequest = TransferMoneyRequest.builder()
                .senderAccountId(senderAccountId)
                .receiverAccountId(receiverAccountId)
                .amount(amount)
                .build();
        // пополняем счет
        UserSteps.depositMoney(userSpec, senderAccountId, MAX_DEPOSIT_SUM);
        UserSteps.depositMoney(userSpec, senderAccountId, MAX_DEPOSIT_SUM);
        UserSteps.depositMoney(userSpec, senderAccountId, MAX_DEPOSIT_SUM);

        currentBalance = (float) getAccountBalance(senderAccountId);

        TransferMoneyResponse transferMoneyResponse = new ValidatedCrudRequester<TransferMoneyResponse>
                (userSpec, Endpoint.TRANSFER, ResponseSpecs.requestReturnsOK())
                .post(transferMoneyRequest);

        ModelAssertions.assertThatModels(transferMoneyRequest, transferMoneyResponse);
        softly.assertThat(transferMoneyResponse.getMessage()).isEqualTo(TRANSFER_SUCCESSFUL_MESSAGE);

        List<GetAccountsResponse> accounts = new ValidatedCrudRequester<GetAccountsResponse>
                (userSpec, Endpoint.CUSTOMER_ACCOUNTS, ResponseSpecs.requestReturnsOK())
                .getList();

        softly.assertThat(accounts.stream()
                        .filter(a -> a.getId() == senderAccountId)
                        .findFirst()
                        .orElseThrow()
                        .getBalance())
                .isEqualTo(currentBalance - amount);
    }

    @Test
    // успешный перевод на чужой счет
    public void userCanTransferMoneyToSomeoneAccountWithValidSum() {
        // создание второго пользователя
        CreateUserRequest userRequestForSecondUser = AdminSteps.createUser();
        RequestSpecification userSpecForSecondUser =
                RequestSpecs.authAsUser(userRequestForSecondUser.getUsername(), userRequestForSecondUser.getPassword());
        // создание счета второго пользователя
        CreateAccountsResponse accountForSecondUserResponse = UserSteps.createAccount(userSpecForSecondUser);
        int secondUserAccountId = accountForSecondUserResponse.getId();

        TransferMoneyRequest transferMoneyRequest = TransferMoneyRequest.builder()
                .senderAccountId(senderAccountId)
                .receiverAccountId(secondUserAccountId)
                .amount(VALID_MIN_SUM)
                .build();
        // пополняем счет и сохраняем баланс
        UserSteps.depositMoney(userSpec, senderAccountId, DEFAULT_SUM);

        currentBalance = (float) getAccountBalance(senderAccountId);

        TransferMoneyResponse transferMoneyResponse = new ValidatedCrudRequester<TransferMoneyResponse>
                (userSpec, Endpoint.TRANSFER, ResponseSpecs.requestReturnsOK())
                .post(transferMoneyRequest);

        ModelAssertions.assertThatModels(transferMoneyRequest, transferMoneyResponse);
        softly.assertThat(transferMoneyResponse.getMessage()).isEqualTo(TRANSFER_SUCCESSFUL_MESSAGE);

        List<GetAccountsResponse> accounts = new ValidatedCrudRequester<GetAccountsResponse>
                (userSpec, Endpoint.CUSTOMER_ACCOUNTS, ResponseSpecs.requestReturnsOK())
                .getList();

        softly.assertThat(accounts.stream()
                        .filter(a -> a.getId() == senderAccountId)
                        .findFirst()
                        .orElseThrow()
                        .getBalance())
                .isEqualTo(currentBalance - VALID_MIN_SUM);
    }

    @ParameterizedTest
    @ValueSource(floats = {ZERO_SUM, NEGATIVE_SUM})
    // перевод суммы меньше минимальной 0.01, ноль и отрицательное число
    public void userCantTransferMoneyBelowMinSum(float amount) {
        TransferMoneyRequest transferMoneyRequest = TransferMoneyRequest.builder()
                .senderAccountId(senderAccountId)
                .receiverAccountId(receiverAccountId)
                .amount(amount)
                .build();
        // пополняем счет и сохраняем баланс
        UserSteps.depositMoney(userSpec, senderAccountId, DEFAULT_SUM);

        currentBalance = (float) getAccountBalance(senderAccountId);

        new CrudRequester(userSpec, Endpoint.TRANSFER, ResponseSpecs.requestReturnErrorInBody(TRANSFER_LESS_MIN_SUM_ERROR))
                .post(transferMoneyRequest);

        List<GetAccountsResponse> accounts = new ValidatedCrudRequester<GetAccountsResponse>
                (userSpec, Endpoint.CUSTOMER_ACCOUNTS, ResponseSpecs.requestReturnsOK())
                .getList();

        softly.assertThat(accounts.stream()
                        .filter(a -> a.getId() == senderAccountId)
                        .findFirst()
                        .orElseThrow()
                        .getBalance())
                .isEqualTo(currentBalance);
    }

    @Test
    // перевод суммы больше максимально допустимой, 10 000.01
    public void userCantTransferMoneyAboveMaxSum() {
        TransferMoneyRequest transferMoneyRequest = TransferMoneyRequest.builder()
                .senderAccountId(senderAccountId)
                .receiverAccountId(receiverAccountId)
                .amount(MAX_TRANSFER_SUM + 0.01f)
                .build();
        // пополняем счет и сохраняем баланс
        UserSteps.depositMoney(userSpec, senderAccountId, MAX_DEPOSIT_SUM);
        UserSteps.depositMoney(userSpec, senderAccountId, MAX_DEPOSIT_SUM);
        UserSteps.depositMoney(userSpec, senderAccountId, MAX_DEPOSIT_SUM);

        currentBalance = (float) getAccountBalance(senderAccountId);

        new CrudRequester(userSpec, Endpoint.TRANSFER, ResponseSpecs.requestReturnErrorInBody(TRANSFER_EXCEED_MAX_SUM_ERROR))
                .post(transferMoneyRequest);

        List<GetAccountsResponse> accounts = new ValidatedCrudRequester<GetAccountsResponse>
                (userSpec, Endpoint.CUSTOMER_ACCOUNTS, ResponseSpecs.requestReturnsOK())
                .getList();

        softly.assertThat(accounts.stream()
                        .filter(a -> a.getId() == senderAccountId)
                        .findFirst()
                        .orElseThrow()
                        .getBalance())
                .isEqualTo(currentBalance);
    }

    @Test
    // перевод суммы больше чем на балансе
    public void userCantTransferSumMoreThanOnHisBalance() {
        TransferMoneyRequest transferMoneyRequest = TransferMoneyRequest.builder()
                .senderAccountId(senderAccountId)
                .receiverAccountId(receiverAccountId)
                .amount(DEFAULT_SUM + 0.01f)
                .build();
        // пополняем счет и сохраняем баланс
        UserSteps.depositMoney(userSpec, senderAccountId, DEFAULT_SUM);

        currentBalance = (float) getAccountBalance(senderAccountId);

        new CrudRequester(userSpec, Endpoint.TRANSFER, ResponseSpecs.requestReturnErrorInBody(TRANSFER_INVALID_ERROR))
                .post(transferMoneyRequest);

        List<GetAccountsResponse> accounts = new ValidatedCrudRequester<GetAccountsResponse>
                (userSpec, Endpoint.CUSTOMER_ACCOUNTS, ResponseSpecs.requestReturnsOK())
                .getList();

        softly.assertThat(accounts.stream()
                        .filter(a -> a.getId() == senderAccountId)
                        .findFirst()
                        .orElseThrow()
                        .getBalance())
                .isEqualTo(currentBalance);
    }

    @Test
    // перевод на тот же счет
    public void userCanTransferToSameAccount() {
        TransferMoneyRequest transferMoneyRequest = TransferMoneyRequest.builder()
                .senderAccountId(senderAccountId)
                .receiverAccountId(senderAccountId)
                .amount(DEFAULT_SUM)
                .build();
        // пополняем счет и сохраняем баланс
        UserSteps.depositMoney(userSpec, senderAccountId, DEFAULT_SUM);
        currentBalance = (float) getAccountBalance(senderAccountId);

        TransferMoneyResponse transferMoneyResponse = new ValidatedCrudRequester<TransferMoneyResponse>
                (userSpec, Endpoint.TRANSFER, ResponseSpecs.requestReturnsOK())
                .post(transferMoneyRequest);

        ModelAssertions.assertThatModels(transferMoneyRequest, transferMoneyResponse);
        softly.assertThat(transferMoneyResponse.getMessage()).isEqualTo(TRANSFER_SUCCESSFUL_MESSAGE);

        List<GetAccountsResponse> accounts = new ValidatedCrudRequester<GetAccountsResponse>
                (userSpec, Endpoint.CUSTOMER_ACCOUNTS, ResponseSpecs.requestReturnsOK())
                .getList();

        softly.assertThat(accounts.stream()
                        .filter(a -> a.getId() == senderAccountId)
                        .findFirst()
                        .orElseThrow()
                        .getBalance())
                .isEqualTo(currentBalance);
    }

    @Test
    // перевод на несуществующий счет
    public void userCantTransferToNonExistingAccount() {
        TransferMoneyRequest transferMoneyRequest = TransferMoneyRequest.builder()
                .senderAccountId(senderAccountId)
                .receiverAccountId(NON_EXISTING_ACCOUNT)
                .amount(DEFAULT_SUM)
                .build();
        // пополняем счет
        UserSteps.depositMoney(userSpec, senderAccountId, DEFAULT_SUM - 1);
        currentBalance = (float) getAccountBalance(senderAccountId);

        new CrudRequester(userSpec, Endpoint.TRANSFER, ResponseSpecs.requestReturnErrorInBody(TRANSFER_INVALID_ERROR))
                .post(transferMoneyRequest);

        List<GetAccountsResponse> accounts = new ValidatedCrudRequester<GetAccountsResponse>
                (userSpec, Endpoint.CUSTOMER_ACCOUNTS, ResponseSpecs.requestReturnsOK())
                .getList();

        softly.assertThat(accounts.stream()
                        .filter(a -> a.getId() == senderAccountId)
                        .findFirst()
                        .orElseThrow()
                        .getBalance())
                .isEqualTo(currentBalance);
    }

    @Test
    // перевод с не своего счета
    public void userCantTransferMoneyFromNotHisAccount() {
        TransferMoneyRequest transferMoneyRequest = TransferMoneyRequest.builder()
                .senderAccountId(NON_EXISTING_ACCOUNT)
                .receiverAccountId(senderAccountId)
                .amount(VALID_MIN_SUM)
                .build();

        UserSteps.depositMoney(userSpec, senderAccountId, DEFAULT_SUM);
        currentBalance = (float) getAccountBalance(senderAccountId);

        new CrudRequester(userSpec, Endpoint.TRANSFER, ResponseSpecs.requestReturnForbidden(UNAUTHORIZED_ACCESS_ERROR))
                .post(transferMoneyRequest);

        List<GetAccountsResponse> accounts = new ValidatedCrudRequester<GetAccountsResponse>
                (userSpec, Endpoint.CUSTOMER_ACCOUNTS, ResponseSpecs.requestReturnsOK())
                .getList();

        softly.assertThat(accounts.stream()
                        .filter(a -> a.getId() == senderAccountId)
                        .findFirst()
                        .orElseThrow()
                        .getBalance())
                .isEqualTo(currentBalance);
    }
}
