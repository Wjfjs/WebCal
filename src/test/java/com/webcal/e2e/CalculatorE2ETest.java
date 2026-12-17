package com.webcal.e2e;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.options.AriaRole;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

/** 브라우저 E2E. 실행: {@code .\gradlew.bat e2eTest} (PC에 설치된 Microsoft Edge 필요). */
@Tag("e2e")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CalculatorE2ETest {

    @LocalServerPort
    int port;

    static Playwright playwright;
    static Browser browser;

    BrowserContext context;
    Page page;

    @BeforeAll
    static void launchBrowser() {
        playwright = Playwright.create();
        browser = playwright.chromium().launch(new BrowserType.LaunchOptions()
                .setChannel("msedge")
                .setHeadless(true));
    }

    @AfterAll
    static void closeBrowser() {
        browser.close();
        playwright.close();
    }

    @BeforeEach
    void openPage() {
        String base = "http://localhost:" + port;
        context = browser.newContext();
        context.request().delete(base + "/api/history"); // 테스트 간 기록 초기화
        page = context.newPage();
        page.navigate(base);
    }

    @AfterEach
    void closeContext() {
        context.close();
    }

    private void click(String label) {
        page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName(label).setExact(true)).click();
    }

    private Locator result() {
        return page.locator("#result");
    }

    // 테스트 18
    @Test
    void buttonsCalculateOnePlusTwo() {
        click("1");
        click("+");
        click("2");
        click("=");

        assertThat(result()).hasText("3");
    }

    // 테스트 19
    @Test
    void keyboardCalculatesOnePlusTwo() {
        page.keyboard().type("1+2");
        page.keyboard().press("Enter");

        assertThat(result()).hasText("3");
    }

    @Test
    void keyboardBackspaceAndEscapeEditTheExpression() {
        page.keyboard().type("12");
        page.keyboard().press("Backspace");
        assertThat(result()).hasText("1");

        page.keyboard().press("Escape");
        assertThat(result()).hasText("0");
    }

    @Test
    void continuesCalculatingFromThePreviousResult() {
        page.keyboard().type("1+2");
        page.keyboard().press("Enter");
        assertThat(result()).hasText("3"); // 응답이 반영된 뒤에 이어서 입력
        page.keyboard().type("*3");
        page.keyboard().press("Enter");

        assertThat(result()).hasText("9");
    }

    // 테스트 20
    @Test
    void divisionByZeroShowsErrorMessage() {
        page.keyboard().type("1/0");
        page.keyboard().press("Enter");

        assertThat(page.locator("#error")).hasText("0으로 나눌 수 없습니다.");
        assertThat(page.locator("#history li")).hasCount(0);
    }

    // 테스트 21
    @Test
    void clickingAHistoryItemRestoresTheExpression() {
        page.keyboard().type("1+2");
        page.keyboard().press("Enter");
        assertThat(page.locator("#history li")).hasCount(1);

        page.keyboard().press("Escape");
        page.locator("#history li button").first().click();

        assertThat(result()).hasText("1+2");
    }

    @Test
    void clearHistoryButtonEmptiesThePanel() {
        page.keyboard().type("2*3");
        page.keyboard().press("Enter");
        assertThat(page.locator("#history li")).hasCount(1);

        page.locator("#clear-history").click();

        assertThat(page.locator("#history li")).hasCount(0);
        assertThat(page.locator("#history-empty")).isVisible();
    }
}
