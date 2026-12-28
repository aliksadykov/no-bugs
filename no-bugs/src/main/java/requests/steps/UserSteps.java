package requests.steps;

import io.restassured.specification.RequestSpecification;
import models.CreateAccountsResponse;
import models.DepositMoneyRequest;
import models.DepositMoneyResponse;
import requests.skeleton.Endpoint;
import requests.skeleton.requesters.ValidatedCrudRequester;
import specs.ResponseSpecs;

public class UserSteps {
    public static CreateAccountsResponse createAccount(RequestSpecification userSpec) {
        return new ValidatedCrudRequester<CreateAccountsResponse>(
                userSpec,
                Endpoint.ACCOUNTS,
                ResponseSpecs.entityWasCreated())
                .post(null);
    }

    public static DepositMoneyResponse depositMoney(RequestSpecification userSpec, int accountID, float balance) {
        DepositMoneyRequest depositMoneyRequest = DepositMoneyRequest.builder()
                .id(accountID)
                .balance(balance)
                .build();

        return new ValidatedCrudRequester<DepositMoneyResponse>
                (userSpec, Endpoint.DEPOSIT, ResponseSpecs.requestReturnsOK())
                .post(depositMoneyRequest);
    }
}
