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

public class DepositMoneyTest {
    static String userAuthHeader;
    static int accountID;
    static float initialBalance;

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
                          "username": "kate2041",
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
                          "username": "kate2041",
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
        // создаем аккаунт(счет)
        accountID = given()
                .header("Authorization", userAuthHeader)
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .post("http://localhost:4111/api/v1/accounts")
                .then()
                .assertThat()
                .statusCode(201)
                .extract()
                .path("id");

        initialBalance = given()
                .header("Authorization", userAuthHeader)
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .get("http://localhost:4111/api/v1/customer/accounts")
                .then()
                .assertThat()
                .statusCode(200)
                .extract()
                .path("find { it.id == " + accountID + " }.balance");
    }

    @ParameterizedTest
    @ValueSource(floats = {0.01f, 4999.99f, 5000.00f})
    public void userCanDepositMoneyOnHisOwnAccount(float balance) {
        String requestBody = String.format(
                """
                        {
                          "id": %s,
                          "balance": %s
                        }
                        """, accountID, balance);

        // пополнение счета на валидную сумму до 5000.00
        given()
                .header("Authorization", userAuthHeader)
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .body(requestBody)
                .post("http://localhost:4111/api/v1/accounts/deposit")
                .then()
                .assertThat()
                .statusCode(200)
                .body("id", Matchers.equalTo(accountID))
                .body("balance", Matchers.equalTo(balance))
                .body("transactions.amount",
                        Matchers.hasItem(balance));
        given()
                .header("Authorization", userAuthHeader)
                .get("http://localhost:4111/api/v1/customer/accounts")
                .then()
                .statusCode(200)
                .body("find { it.id == " + accountID + " }.balance",
                        Matchers.equalTo(initialBalance + balance));
    }

    @Test
    public void unauthorizedUserCantDepositMoney() {
        // пополнение не авторизованным пользователем
        given()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .body("""
                        {
                          "id": 1,
                          "balance": 10.00
                        }
                        """)
                .post("http://localhost:4111/api/v1/accounts/deposit")
                .then()
                .assertThat()
                .statusCode(401);
        // проверка баланса через гет
        given()
                .header("Authorization", userAuthHeader)
                .get("http://localhost:4111/api/v1/customer/accounts")
                .then()
                .statusCode(200)
                .body("find { it.id == " + accountID + " }.balance",
                        Matchers.equalTo(initialBalance));
    }

    @ParameterizedTest
    @ValueSource(floats = {0.00f, -0.01f})
    public void userCantDepositSumLessThan001(float balance) {
        String requestBody = String.format(
                """
                        {
                          "id": %s,
                          "balance": %s
                        }
                        """, accountID, balance);
        // пополнение счета на не валидную сумму меньше 0.01
        given()
                .header("Authorization", userAuthHeader)
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .body(requestBody)
                .post("http://localhost:4111/api/v1/accounts/deposit")
                .then()
                .assertThat()
                .statusCode(400)
                .body(Matchers.equalTo("Deposit amount must be at least 0.01"));

        given()
                .header("Authorization", userAuthHeader)
                .get("http://localhost:4111/api/v1/customer/accounts")
                .then()
                .statusCode(200)
                .body("find { it.id == " + accountID + " }.balance",
                        Matchers.equalTo(initialBalance));
    }

    @Test
    public void userCantDepositSumMoreThan5000() {
        String requestBody = String.format(
                """
                        {
                          "id": %s,
                          "balance": 5000.01
                        }
                        """, accountID);
        // пополнение счета на не валидную сумму больше 5000.00
        given()
                .header("Authorization", userAuthHeader)
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .body(requestBody)
                .post("http://localhost:4111/api/v1/accounts/deposit")
                .then()
                .assertThat()
                .statusCode(400)
                .body(Matchers.equalTo("Deposit amount cannot exceed 5000"));

        given()
                .header("Authorization", userAuthHeader)
                .get("http://localhost:4111/api/v1/customer/accounts")
                .then()
                .statusCode(200)
                .body("find { it.id == " + accountID + " }.balance",
                        Matchers.equalTo(initialBalance));
    }

    @Test
    public void userCantDepositToNonExistingAccount() {
        // пополнение не существующего счета
        given()
                .header("Authorization", userAuthHeader)
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .body("""
                        {
                          "id": 999999,
                          "balance": 50
                        }
                        """)
                .post("http://localhost:4111/api/v1/accounts/deposit")
                .then()
                .assertThat()
                .statusCode(403)
                .body(Matchers.equalTo("Unauthorized access to account"));

        given()
                .header("Authorization", userAuthHeader)
                .get("http://localhost:4111/api/v1/customer/accounts")
                .then()
                .assertThat()
                .statusCode(200)
                .body("id", Matchers.not(Matchers.hasItem(999999)));
    }
}
