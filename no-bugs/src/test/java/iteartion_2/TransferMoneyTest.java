package iteartion_2;

import testdata.RandomData;
import io.restassured.specification.RequestSpecification;
import models.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import requests.*;
import specs.RequestSpecs;
import specs.ResponseSpecs;

import java.util.List;

import static testdata.TestData.*;

public class TransferMoneyTest extends BaseTest {
    private RequestSpecification userSpec;
    private int senderAccountId;
    private int receiverAccountId;
    private float currentBalance;

    public void depositMoneyAndSaveBalance(float balance) {
        DepositMoneyRequest depositMoneyRequest = DepositMoneyRequest.builder()
                .id(senderAccountId)
                .balance(balance)
                .build();

        new DepositMoneyRequester(userSpec, ResponseSpecs.requestReturnsOK())
                .post(depositMoneyRequest);
        currentBalance = new GetAccountsRequester(userSpec, ResponseSpecs.requestReturnsOK())
                .post(null)
                .extract()
                .path("find { it.id == " + senderAccountId + " }.balance");
    }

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
        // создание первого счета
        senderAccountId = new CreateAccountRequester(userSpec, ResponseSpecs.entityWasCreated())
                .post(null)
                .extract()
                .path("id");
        // создание второго счета
        receiverAccountId = new CreateAccountRequester(userSpec, ResponseSpecs.entityWasCreated())
                .post(null)
                .extract()
                .path("id");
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
        depositMoneyAndSaveBalance(MAX_DEPOSIT_SUM);
        depositMoneyAndSaveBalance(MAX_DEPOSIT_SUM);
        depositMoneyAndSaveBalance(MAX_DEPOSIT_SUM);

        TransferMoneyResponse transferMoneyResponse = new TransferMoneyRequester(userSpec, ResponseSpecs.requestReturnsOK())
                .post(transferMoneyRequest)
                .extract()
                .as(TransferMoneyResponse.class);

        softly.assertThat(transferMoneyRequest.getSenderAccountId()).isEqualTo(transferMoneyResponse.getSenderAccountId());
        softly.assertThat(transferMoneyRequest.getReceiverAccountId()).isEqualTo(transferMoneyResponse.getReceiverAccountId());
        softly.assertThat(transferMoneyResponse.getMessage()).isEqualTo(TRANSFER_SUCCESSFUL_MESSAGE);

        var accountResponse = new GetAccountsRequester(userSpec, ResponseSpecs.requestReturnsOK())
                .post(null)
                .extract();

        softly.assertThat((Float) accountResponse.path("find { it.id == " + senderAccountId + " }.balance"))
                .isEqualTo(currentBalance - amount);
    }

    @Test
    // успешный перевод на чужой счет
    public void userCanTransferMoneyToSomeoneAccountWithValidSum() {
        // создание второго пользователя
        CreateUserRequest userRequestForSecondUser = CreateUserRequest.builder()
                .username(RandomData.getUserName())
                .password(RandomData.getUserPassword())
                .role(UserRole.USER.toString())
                .build();

        new AdminCreateUserRequester(
                RequestSpecs.adminSpec(),
                ResponseSpecs.entityWasCreated())
                .post(userRequestForSecondUser);

        RequestSpecification userSpecForSecondUser =
                RequestSpecs.authAsUser(userRequestForSecondUser.getUsername(), userRequestForSecondUser.getPassword());
        // создание счета второго пользователя
        int secondUserAccountId = new CreateAccountRequester(userSpecForSecondUser, ResponseSpecs.entityWasCreated())
                .post(null)
                .extract()
                .path("id");

        TransferMoneyRequest transferMoneyRequest = TransferMoneyRequest.builder()
                .senderAccountId(senderAccountId)
                .receiverAccountId(secondUserAccountId)
                .amount(VALID_MIN_SUM)
                .build();
        // пополняем счет и сохраняем баланс
        depositMoneyAndSaveBalance(DEFAULT_SUM);

        TransferMoneyResponse transferMoneyResponse = new TransferMoneyRequester(userSpec, ResponseSpecs.requestReturnsOK())
                .post(transferMoneyRequest)
                .extract()
                .as(TransferMoneyResponse.class);

        softly.assertThat(transferMoneyRequest.getSenderAccountId()).isEqualTo(transferMoneyResponse.getSenderAccountId());
        softly.assertThat(transferMoneyRequest.getReceiverAccountId()).isEqualTo(transferMoneyResponse.getReceiverAccountId());
        softly.assertThat(transferMoneyResponse.getMessage()).isEqualTo(TRANSFER_SUCCESSFUL_MESSAGE);

        var accountResponse = new GetAccountsRequester(userSpec, ResponseSpecs.requestReturnsOK())
                .post(null)
                .extract();

        softly.assertThat((Float) accountResponse.path("find { it.id == " + senderAccountId + " }.balance"))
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
        depositMoneyAndSaveBalance(DEFAULT_SUM);

        new TransferMoneyRequester(userSpec, ResponseSpecs.requestReturnErrorInBody(TRANSFER_LESS_MIN_SUM_ERROR))
                .post(transferMoneyRequest);

        var accountResponse = new GetAccountsRequester(userSpec, ResponseSpecs.requestReturnsOK())
                .post(null)
                .extract();

        softly.assertThat((Float) accountResponse.path("find { it.id == " + senderAccountId + " }.balance"))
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
        depositMoneyAndSaveBalance(MAX_DEPOSIT_SUM);
        depositMoneyAndSaveBalance(MAX_DEPOSIT_SUM);
        depositMoneyAndSaveBalance(MAX_DEPOSIT_SUM);

        new TransferMoneyRequester(userSpec, ResponseSpecs.requestReturnErrorInBody(TRANSFER_EXCEED_MAX_SUM_ERROR))
                .post(transferMoneyRequest);

        var accountResponse = new GetAccountsRequester(userSpec, ResponseSpecs.requestReturnsOK())
                .post(null)
                .extract();

        softly.assertThat((Float) accountResponse.path("find { it.id == " + senderAccountId + " }.balance"))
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
        depositMoneyAndSaveBalance(DEFAULT_SUM);

        new TransferMoneyRequester(userSpec, ResponseSpecs.requestReturnErrorInBody(TRANSFER_INVALID_ERROR))
                .post(transferMoneyRequest);

        var accountResponse = new GetAccountsRequester(userSpec, ResponseSpecs.requestReturnsOK())
                .post(null)
                .extract();

        softly.assertThat((Float) accountResponse.path("find { it.id == " + senderAccountId + " }.balance"))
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
        depositMoneyAndSaveBalance(DEFAULT_SUM);

        TransferMoneyResponse transferMoneyResponse = new TransferMoneyRequester(userSpec, ResponseSpecs.requestReturnsOK())
                .post(transferMoneyRequest)
                .extract()
                .as(TransferMoneyResponse.class);

        softly.assertThat(transferMoneyRequest.getSenderAccountId()).isEqualTo(transferMoneyResponse.getSenderAccountId());
        softly.assertThat(transferMoneyRequest.getReceiverAccountId()).isEqualTo(transferMoneyResponse.getReceiverAccountId());
        softly.assertThat(transferMoneyResponse.getMessage()).isEqualTo(TRANSFER_SUCCESSFUL_MESSAGE);

        var accountResponse = new GetAccountsRequester(userSpec, ResponseSpecs.requestReturnsOK())
                .post(null)
                .extract();

        softly.assertThat((Float) accountResponse.path("find { it.id == " + senderAccountId + " }.balance"))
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
        depositMoneyAndSaveBalance(DEFAULT_SUM - 1);

        new TransferMoneyRequester(userSpec, ResponseSpecs.requestReturnErrorInBody(TRANSFER_INVALID_ERROR))
                .post(transferMoneyRequest);

        var accountResponse = new GetAccountsRequester(userSpec, ResponseSpecs.requestReturnsOK())
                .post(null)
                .extract();

        softly.assertThat((Float) accountResponse.path("find { it.id == " + senderAccountId + " }.balance"))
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
        depositMoneyAndSaveBalance(DEFAULT_SUM);

        new TransferMoneyRequester(userSpec, ResponseSpecs.requestReturnForbidden(UNAUTHORIZED_ACCESS_ERROR))
                .post(transferMoneyRequest);

        var accountResponse = new GetAccountsRequester(userSpec, ResponseSpecs.requestReturnsOK())
                .post(null)
                .extract();

        softly.assertThat((List<Integer>) accountResponse.path("id"))
                .doesNotContain(NON_EXISTING_ACCOUNT);

        softly.assertThat((Float) accountResponse.path("find { it.id == " + senderAccountId + " }.balance"))
                .isEqualTo(currentBalance);
    }
}
