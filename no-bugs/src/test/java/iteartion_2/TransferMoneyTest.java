package iteartion_2;

import io.restassured.RestAssured;
import io.restassured.filter.log.RequestLoggingFilter;
import io.restassured.filter.log.ResponseLoggingFilter;
import io.restassured.http.ContentType;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static io.restassured.RestAssured.given;

public class TransferMoneyTest {
    static String userAuthHeader;
    static int senderAccountId;
    static int receiverAccountId;
    static float initialBalance;

    public static void depositMoney(float balance) {
        String requestBody = String.format(
                """
                        {
                          "id": %s,
                          "balance": %s
                        }
                        """, senderAccountId, balance);
        given()
                .header("Authorization", userAuthHeader)
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .body(requestBody)
                .post("http://localhost:4111/api/v1/accounts/deposit")
                .then()
                .assertThat()
                .statusCode(200);
    }

    @BeforeAll
    public static void setupRestAssured() {
        RestAssured.filters(
                List.of(new RequestLoggingFilter(),
                        new ResponseLoggingFilter()));
    }

    @BeforeAll
    public static void setupUser() {
        // создание пользователя
        given()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .header("Authorization", "Basic YWRtaW46YWRtaW4=")
                .body("""
                        {
                          "username": "kate2035",
                          "password": "Kate2011#",
                          "role": "USER"
                        }
                        """)
                .post("http://localhost:4111/api/v1/admin/users")
                .then()
                .assertThat()
                .statusCode(201);
        // получаем токен юзера
        userAuthHeader = given()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .body("""
                        {
                          "username": "kate2035",
                          "password": "Kate2011#"
                        }
                        """)
                .post("http://localhost:4111/api/v1/auth/login")
                .then()
                .assertThat()
                .statusCode(200)
                .extract()
                .header("Authorization");
    }

    @BeforeEach
    public void setupAccount() {
        // создаем счет отправки
        senderAccountId = given()
                .header("Authorization", userAuthHeader)
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .post("http://localhost:4111/api/v1/accounts")
                .then()
                .assertThat()
                .statusCode(201)
                .extract()
                .path("id");
        // создаем счет получения
        receiverAccountId = given()
                .header("Authorization", userAuthHeader)
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .post("http://localhost:4111/api/v1/accounts")
                .then()
                .assertThat()
                .statusCode(201)
                .extract()
                .path("id");
    }

    @ParameterizedTest
    @ValueSource(floats = {0.01f, 10000.00f})
    public void userCanTransferMoneyOnHisOwnAccountWithValidSum(float amount) {
        String requestBody = String.format(
                """
                        {
                          "senderAccountId": %s,
                          "receiverAccountId": %s,
                          "amount": %s
                        }
                        """, senderAccountId, receiverAccountId, amount);
        // пополняем счет
        depositMoney(5000.00f);
        depositMoney(5000.00f);
        depositMoney(5000.00f);
        // сохраняем значение баланса
        initialBalance = given()
                .header("Authorization", userAuthHeader)
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .get("http://localhost:4111/api/v1/customer/accounts")
                .then()
                .assertThat()
                .statusCode(200)
                .extract()
                .path("find { it.id == " + senderAccountId + " }.balance");

        // перевод денег суммы от 0.01 до 10 000.00
        given()
                .header("Authorization", userAuthHeader)
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .body(requestBody)
                .post("http://localhost:4111/api/v1/accounts/transfer")
                .then()
                .assertThat()
                .statusCode(200)
                .body("message", Matchers.equalTo("Transfer successful"))
                .body("senderAccountId", Matchers.equalTo(senderAccountId))
                .body("receiverAccountId", Matchers.equalTo(receiverAccountId));
        given()
                .header("Authorization", userAuthHeader)
                .get("http://localhost:4111/api/v1/customer/accounts")
                .then()
                .statusCode(200)
                .body("find { it.id == " + senderAccountId + " }.balance",
                        Matchers.equalTo(initialBalance - amount));
    }

    @Test
    public void userCanTransferMoneyToSomeoneAccountWithValidSum() {
        // создание второго пользователя
        given()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .header("Authorization", "Basic YWRtaW46YWRtaW4=")
                .body("""
                        {
                          "username": "jane2004",
                          "password": "Jane2011#",
                          "role": "USER"
                        }
                        """)
                .post("http://localhost:4111/api/v1/admin/users")
                .then()
                .assertThat()
                .statusCode(201);
        // получаем токен второго юзера
        String user2AuthHeader = given()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .body("""
                        {
                          "username": "jane2004",
                          "password": "Jane2011#"
                        }
                        """)
                .post("http://localhost:4111/api/v1/auth/login")
                .then()
                .assertThat()
                .statusCode(200)
                .extract()
                .header("Authorization");
        // создаем счет для отправки у второго юзера
        int receiverAccountId2 = given()
                .header("Authorization", user2AuthHeader)
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .post("http://localhost:4111/api/v1/accounts")
                .then()
                .assertThat()
                .statusCode(201)
                .extract()
                .path("id");

        String requestBody = String.format(
                """
                        {
                          "senderAccountId": %s,
                          "receiverAccountId": %s,
                          "amount": 9999.00
                        }
                        """, senderAccountId, receiverAccountId2);
        // пополняем счет
        depositMoney(5000.00f);
        depositMoney(5000.00f);

        initialBalance = given()
                .header("Authorization", userAuthHeader)
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .get("http://localhost:4111/api/v1/customer/accounts")
                .then()
                .assertThat()
                .statusCode(200)
                .extract()
                .path("find { it.id == " + senderAccountId + " }.balance");

        // перевод на чужой счет 9999.99
        given()
                .header("Authorization", userAuthHeader)
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .body(requestBody)
                .post("http://localhost:4111/api/v1/accounts/transfer")
                .then()
                .assertThat()
                .statusCode(200)
                .body("message", Matchers.equalTo("Transfer successful"))
                .body("senderAccountId", Matchers.equalTo(senderAccountId))
                .body("receiverAccountId", Matchers.equalTo(receiverAccountId2));

        given()
                .header("Authorization", userAuthHeader)
                .get("http://localhost:4111/api/v1/customer/accounts")
                .then()
                .statusCode(200)
                .body("find { it.id == " + senderAccountId + " }.balance",
                        Matchers.equalTo(initialBalance - 9999.00f));
    }

    @ParameterizedTest
    @ValueSource(doubles = {0, -0.01})
    // перевод суммы меньше минимальной 0.01, ноль и отрицательное число
    public void userCantTransferMoneyBelowMinSum(double amount) {
        String requestBody = String.format(
                """
                        {
                          "senderAccountId": %s,
                          "receiverAccountId": %s,
                          "amount": %s
                        }
                        """, senderAccountId, receiverAccountId, amount);
        // пополняем счет
        depositMoney(100);
        initialBalance = given()
                .header("Authorization", userAuthHeader)
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .get("http://localhost:4111/api/v1/customer/accounts")
                .then()
                .assertThat()
                .statusCode(200)
                .extract()
                .path("find { it.id == " + senderAccountId + " }.balance");

        given()
                .header("Authorization", userAuthHeader)
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .body(requestBody)
                .post("http://localhost:4111/api/v1/accounts/transfer")
                .then()
                .assertThat()
                .statusCode(400)
                .body(Matchers.equalTo("Transfer amount must be at least 0.01"));

        given()
                .header("Authorization", userAuthHeader)
                .get("http://localhost:4111/api/v1/customer/accounts")
                .then()
                .statusCode(200)
                .body("find { it.id == " + senderAccountId + " }.balance",
                        Matchers.equalTo(initialBalance));
    }

    @Test
    // перевод суммы больше максимально допустимой, 10 000.01
    public void userCantTransferMoneyAboveMaxSum() {
        String requestBody = String.format(
                """
                        {
                          "senderAccountId": %s,
                          "receiverAccountId": %s,
                          "amount": 10000.01
                        }
                        """, senderAccountId, receiverAccountId);
        // пополняем счет
        depositMoney(5000);
        depositMoney(5000);
        depositMoney(5000);
        initialBalance = given()
                .header("Authorization", userAuthHeader)
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .get("http://localhost:4111/api/v1/customer/accounts")
                .then()
                .assertThat()
                .statusCode(200)
                .extract()
                .path("find { it.id == " + senderAccountId + " }.balance");

        given()
                .header("Authorization", userAuthHeader)
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .body(requestBody)
                .post("http://localhost:4111/api/v1/accounts/transfer")
                .then()
                .assertThat()
                .statusCode(400)
                .body(Matchers.equalTo("Transfer amount cannot exceed 10000"));
        given()
                .header("Authorization", userAuthHeader)
                .get("http://localhost:4111/api/v1/customer/accounts")
                .then()
                .statusCode(200)
                .body("find { it.id == " + senderAccountId + " }.balance",
                        Matchers.equalTo(initialBalance));
    }

    @Test
    // перевод суммы больше чем на балансе
    public void userCantTransferSumMoreThanOnHisBalance() {
        String requestBody = String.format(
                """
                        {
                          "senderAccountId": %s,
                          "receiverAccountId": %s,
                          "amount": 100.01
                        }
                        """, senderAccountId, receiverAccountId);
        // пополняем счет
        depositMoney(100);
        initialBalance = given()
                .header("Authorization", userAuthHeader)
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .get("http://localhost:4111/api/v1/customer/accounts")
                .then()
                .assertThat()
                .statusCode(200)
                .extract()
                .path("find { it.id == " + senderAccountId + " }.balance");

        given()
                .header("Authorization", userAuthHeader)
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .body(requestBody)
                .post("http://localhost:4111/api/v1/accounts/transfer")
                .then()
                .assertThat()
                .statusCode(400)
                .body(Matchers.equalTo("Invalid transfer: insufficient funds or invalid accounts"));
        given()
                .header("Authorization", userAuthHeader)
                .get("http://localhost:4111/api/v1/customer/accounts")
                .then()
                .statusCode(200)
                .body("find { it.id == " + senderAccountId + " }.balance",
                        Matchers.equalTo(initialBalance));
    }

    @Test
    // перевод на тот же счет
    public void userCanTransferToSameAccount() {
        String requestBody = String.format(
                """
                        {
                          "senderAccountId": %s,
                          "receiverAccountId": %s,
                          "amount": 10.0
                        }
                        """, senderAccountId, senderAccountId);
        // пополняем счет
        depositMoney(20);
        initialBalance = given()
                .header("Authorization", userAuthHeader)
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .get("http://localhost:4111/api/v1/customer/accounts")
                .then()
                .assertThat()
                .statusCode(200)
                .extract()
                .path("find { it.id == " + senderAccountId + " }.balance");

        given()
                .header("Authorization", userAuthHeader)
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .body(requestBody)
                .post("http://localhost:4111/api/v1/accounts/transfer")
                .then()
                .assertThat()
                .statusCode(200)
                .body("message", Matchers.equalTo("Transfer successful"));
        given()
                .header("Authorization", userAuthHeader)
                .get("http://localhost:4111/api/v1/customer/accounts")
                .then()
                .statusCode(200)
                .body("find { it.id == " + senderAccountId + " }.balance",
                        Matchers.equalTo(initialBalance));
    }

    @Test
    // перевод на несуществующий счет
    public void userCantTransferToNonExistingAccount() {
        String requestBody = String.format(
                """
                        {
                          "senderAccountId": %s,
                          "receiverAccountId": 99999999999,
                          "amount": 10
                        }
                        """, senderAccountId);
        // пополняем счет
        depositMoney(20);
        initialBalance = given()
                .header("Authorization", userAuthHeader)
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .get("http://localhost:4111/api/v1/customer/accounts")
                .then()
                .assertThat()
                .statusCode(200)
                .extract()
                .path("find { it.id == " + senderAccountId + " }.balance");

        given()
                .header("Authorization", userAuthHeader)
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .body(requestBody)
                .post("http://localhost:4111/api/v1/accounts/transfer")
                .then()
                .assertThat()
                .statusCode(400)
                .body(Matchers.equalTo("Invalid transfer: insufficient funds or invalid accounts"));

        given()
                .header("Authorization", userAuthHeader)
                .get("http://localhost:4111/api/v1/customer/accounts")
                .then()
                .statusCode(200)
                .body("find { it.id == " + senderAccountId + " }.balance",
                        Matchers.equalTo(initialBalance));
    }

    @Test
    // перевод с не своего счета
    public void userCantTransferMoneyFromNotHisAccount() {
        String requestBody = String.format(
                """
                        {
                          "senderAccountId": 999999999,
                          "receiverAccountId": %s,
                          "amount": 10
                        }
                        """, receiverAccountId);
        // пополняем счет
        depositMoney(100);
        initialBalance = given()
                .header("Authorization", userAuthHeader)
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .get("http://localhost:4111/api/v1/customer/accounts")
                .then()
                .assertThat()
                .statusCode(200)
                .extract()
                .path("find { it.id == " + receiverAccountId + " }.balance");

        given()
                .header("Authorization", userAuthHeader)
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .body(requestBody)
                .post("http://localhost:4111/api/v1/accounts/transfer")
                .then()
                .assertThat()
                .statusCode(403)
                .body(Matchers.equalTo("Unauthorized access to account"));
        given()
                .header("Authorization", userAuthHeader)
                .get("http://localhost:4111/api/v1/customer/accounts")
                .then()
                .statusCode(200)
                .body("find { it.id == " + receiverAccountId + " }.balance",
                        Matchers.equalTo(initialBalance));
    }
}
