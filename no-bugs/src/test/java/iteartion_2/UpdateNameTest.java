package iteartion_2;

import io.restassured.RestAssured;
import io.restassured.filter.log.RequestLoggingFilter;
import io.restassured.filter.log.ResponseLoggingFilter;
import io.restassured.http.ContentType;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static io.restassured.RestAssured.given;

public class UpdateNameTest {
    static String userAuthHeader;
    static String initialName;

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
                          "username": "kate2055",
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
                          "username": "kate2055",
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

    @ParameterizedTest
    @ValueSource(strings = {"John Doe", "J Doe", "John D", "J D"})
    public void userCanUpdateNameWithValidString(String name) {
        String requestBody = String.format(
                """
                        {
                          "name": "%s"
                        }
                        """, name);

        // Валидное имя, два слова разделенных пробелом, оба слова в несколько букв, одно слово в 1 символ
        // второе слово в 1 символ, оба слова в 1 символ
        given()
                .header("Authorization", userAuthHeader)
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .body(requestBody)
                .put("http://localhost:4111/api/v1/customer/profile")
                .then()
                .assertThat()
                .statusCode(200)
                .body("customer.name", Matchers.equalTo(name))
                .body("message", Matchers.equalTo("Profile updated successfully"));
        given()
                .header("Authorization", userAuthHeader)
                .get("http://localhost:4111/api/v1/customer/profile")
                .then()
                .statusCode(200)
                .body("name", Matchers.equalTo(name));
    }

    @ParameterizedTest
    @ValueSource(strings = {"John-One Doe", "John Doe-First", "1 Doe", "1lex Doe", "John 2", "John 2Doe", "1 2",
            "@lex Doe", "John_One", "John.One" })
    public void userCantUpdateNameWithStringContainsNotLetters(String name) {
        initialName = given()
                .header("Authorization", userAuthHeader)
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .get("http://localhost:4111/api/v1/customer/profile")
                .then()
                .assertThat()
                .statusCode(200)
                .extract()
                .path("name");

        String requestBody = String.format(
                """
                        {
                          "name": "%s"
                        }
                        """, name);
        //нельзя применять другие символы кроме букв
        given()
                .header("Authorization", userAuthHeader)
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .body(requestBody)
                .put("http://localhost:4111/api/v1/customer/profile")
                .then()
                .assertThat()
                .statusCode(400)
                .body(Matchers.equalTo("Name must contain two words with letters only"));
        given()
                .header("Authorization", userAuthHeader)
                .get("http://localhost:4111/api/v1/customer/profile")
                .then()
                .statusCode(200)
                .body("name", Matchers.equalTo(initialName));
    }

    @ParameterizedTest
    @ValueSource(strings = {" John Doe", "John Doe ", " John Doe ", " ", "   ", " Joh", "Doe ", "1 2",
            "@lex Doe", })
    public void userCantUpdateNameWithStringContainSpaceNotBetweenWords(String name) {

        initialName = given()
                .header("Authorization", userAuthHeader)
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .get("http://localhost:4111/api/v1/customer/profile")
                .then()
                .assertThat()
                .statusCode(200)
                .extract()
                .path("name");

        String requestBody = String.format(
                """
                        {
                          "name": "%s"
                        }
                        """, name);
        //Ошибка если есть пробел до/после, или имя состоит пробелов
        given()
                .header("Authorization", userAuthHeader)
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .body(requestBody)
                .put("http://localhost:4111/api/v1/customer/profile")
                .then()
                .assertThat()
                .statusCode(400)
                .body(Matchers.equalTo("Name must contain two words with letters only"));
        given()
                .header("Authorization", userAuthHeader)
                .get("http://localhost:4111/api/v1/customer/profile")
                .then()
                .statusCode(200)
                .body("name", Matchers.equalTo(initialName));
    }
}
