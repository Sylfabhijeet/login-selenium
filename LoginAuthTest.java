// ============================================================
// Selenium Automation Suite – Login & Authentication Flow
// Author  : Senior QA Engineer
// Version : 1.0  |  Date: March 2026
// Tools   : Selenium WebDriver + TestNG (Java)
// Run     : mvn test -Dtest=LoginAuthTest
// ============================================================

import org.openqa.selenium.*;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.*;
import org.testng.*;
import org.testng.annotations.*;
import java.time.Duration;
import java.util.List;

public class LoginAuthTest {

    // ── Config ───────────────────────────────────────────────
    private static final String BASE_URL     = "https://demo.testapp.com";
    private static final String VALID_EMAIL  = "testuser@example.com";
    private static final String VALID_PASS   = "Test@12345";
    private static final String WRONG_PASS   = "WrongPass999";

    private WebDriver driver;
    private WebDriverWait wait;
    private LoginPage loginPage;

    // ── Page Object Model ────────────────────────────────────
    static class LoginPage {
        private final WebDriver driver;
        private final WebDriverWait wait;

        // Locators
        private final By emailField    = By.id("email");
        private final By passwordField = By.id("password");
        private final By loginButton   = By.cssSelector("button[type='submit']");
        private final By errorMessage  = By.cssSelector(".error-message");
        private final By welcomeBanner = By.cssSelector(".welcome-banner");
        private final By forgotLink    = By.cssSelector("a[href*='forgot-password']");
        private final By rememberMe    = By.id("remember-me");
        private final By logoutBtn     = By.cssSelector("[data-testid='logout-btn']");
        private final By togglePwd     = By.cssSelector("[data-testid='toggle-password']");

        LoginPage(WebDriver driver, WebDriverWait wait) {
            this.driver = driver;
            this.wait   = wait;
        }

        void navigate() {
            driver.get(BASE_URL + "/login");
            wait.until(ExpectedConditions.visibilityOfElementLocated(emailField));
        }

        void enterEmail(String email) {
            WebElement el = wait.until(ExpectedConditions.elementToBeClickable(emailField));
            el.clear();
            el.sendKeys(email);
        }

        void enterPassword(String password) {
            WebElement el = wait.until(ExpectedConditions.elementToBeClickable(passwordField));
            el.clear();
            el.sendKeys(password);
        }

        void clickLogin() {
            driver.findElement(loginButton).click();
        }

        void login(String email, String password) {
            if (!email.isEmpty())    enterEmail(email);
            if (!password.isEmpty()) enterPassword(password);
            clickLogin();
        }

        String getErrorMessage() {
            return wait.until(ExpectedConditions.visibilityOfElementLocated(errorMessage)).getText();
        }

        boolean isDashboard() {
            return driver.getCurrentUrl().contains("dashboard");
        }

        boolean isOnLoginPage() {
            return driver.getCurrentUrl().contains("login");
        }

        void clickForgotPassword() {
            driver.findElement(forgotLink).click();
        }

        void checkRememberMe() {
            WebElement cb = driver.findElement(rememberMe);
            if (!cb.isSelected()) cb.click();
        }

        void clickLogout() {
            wait.until(ExpectedConditions.elementToBeClickable(logoutBtn)).click();
        }

        String getPasswordFieldType() {
            return driver.findElement(passwordField).getAttribute("type");
        }

        void clickPasswordToggle() {
            driver.findElement(togglePwd).click();
        }

        boolean isWelcomeBannerVisible() {
            try {
                return wait.until(ExpectedConditions.visibilityOfElementLocated(welcomeBanner)).isDisplayed();
            } catch (TimeoutException e) {
                return false;
            }
        }
    }

    // ── Setup & Teardown ─────────────────────────────────────
    @BeforeMethod
    public void setUp() {
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--headless");
        options.addArguments("--no-sandbox");
        options.addArguments("--disable-dev-shm-usage");
        options.addArguments("--window-size=1920,1080");

        driver    = new ChromeDriver(options);
        wait      = new WebDriverWait(driver, Duration.ofSeconds(10));
        loginPage = new LoginPage(driver, wait);
        loginPage.navigate();
    }

    @AfterMethod
    public void tearDown() {
        if (driver != null) driver.quit();
    }

    // ── TC-001: Valid login ───────────────────────────────────
    @Test(description = "TC-001 | Valid login with correct credentials", priority = 1)
    public void testValidLogin() {
        loginPage.login(VALID_EMAIL, VALID_PASS);
        Assert.assertTrue(loginPage.isDashboard(), "Should redirect to dashboard");
        Assert.assertTrue(loginPage.isWelcomeBannerVisible(), "Welcome banner should be visible");
    }

    // ── TC-002: Wrong password ────────────────────────────────
    @Test(description = "TC-002 | Login with incorrect password", priority = 2)
    public void testWrongPassword() {
        loginPage.login(VALID_EMAIL, WRONG_PASS);
        Assert.assertTrue(loginPage.isOnLoginPage(), "Should stay on login page");
        Assert.assertTrue(loginPage.getErrorMessage().contains("Invalid credentials"),
            "Should show invalid credentials error");
    }

    // ── TC-003: Empty email ───────────────────────────────────
    @Test(description = "TC-003 | Login with empty email field", priority = 3)
    public void testEmptyEmail() {
        loginPage.login("", VALID_PASS);
        String error = loginPage.getErrorMessage();
        Assert.assertTrue(error.toLowerCase().matches(".*email.*(required|cannot be empty).*"),
            "Should show email required error. Got: " + error);
    }

    // ── TC-004: Empty password ────────────────────────────────
    @Test(description = "TC-004 | Login with empty password field", priority = 4)
    public void testEmptyPassword() {
        loginPage.login(VALID_EMAIL, "");
        String error = loginPage.getErrorMessage();
        Assert.assertTrue(error.toLowerCase().matches(".*password.*(required|cannot be empty).*"),
            "Should show password required error. Got: " + error);
    }

    // ── TC-005: Invalid email format ──────────────────────────
    @Test(description = "TC-005 | Login with invalid email format", priority = 5)
    public void testInvalidEmailFormat() {
        loginPage.login("invalidemail.com", VALID_PASS);
        String error = loginPage.getErrorMessage();
        Assert.assertTrue(error.toLowerCase().contains("invalid"),
            "Should show invalid email error. Got: " + error);
    }

    // ── TC-006: Account lockout ───────────────────────────────
    @Test(description = "TC-006 | Account lockout after 5 failed attempts", priority = 6)
    public void testAccountLockout() {
        for (int i = 0; i < 5; i++) {
            loginPage.navigate();
            loginPage.login(VALID_EMAIL, WRONG_PASS);
        }
        String error = loginPage.getErrorMessage().toLowerCase();
        Assert.assertTrue(error.contains("locked") || error.contains("too many"),
            "Should show lockout message. Got: " + error);
    }

    // ── TC-007: Forgot password ───────────────────────────────
    @Test(description = "TC-007 | Forgot password link navigates correctly", priority = 7)
    public void testForgotPasswordNavigation() {
        loginPage.clickForgotPassword();
        wait.until(ExpectedConditions.urlContains("forgot-password"));
        Assert.assertTrue(driver.getCurrentUrl().contains("forgot-password"),
            "Should navigate to forgot password page");
    }

    // ── TC-008: Remember Me ───────────────────────────────────
    @Test(description = "TC-008 | Remember Me retains session cookie", priority = 8)
    public void testRememberMe() {
        loginPage.checkRememberMe();
        loginPage.login(VALID_EMAIL, VALID_PASS);
        Assert.assertTrue(loginPage.isDashboard(), "Should redirect to dashboard");

        List<Cookie> cookies = driver.manage().getCookies().stream()
            .filter(c -> c.getName().contains("session") || c.getName().contains("auth"))
            .toList();
        Assert.assertFalse(cookies.isEmpty(), "Session/auth cookie should be present");
    }

    // ── TC-009: SQL Injection ─────────────────────────────────
    @Test(description = "TC-009 | SQL injection in email is blocked", priority = 9)
    public void testSqlInjectionBlocked() {
        loginPage.login("' OR 1=1--", VALID_PASS);
        Assert.assertFalse(loginPage.isDashboard(), "SQL injection must not grant access");

        String bodyText = driver.findElement(By.tagName("body")).getText().toLowerCase();
        Assert.assertFalse(bodyText.contains("sql") || bodyText.contains("syntax error"),
            "DB error must not be exposed to the user");
    }

    // ── TC-010: XSS Injection ─────────────────────────────────
    @Test(description = "TC-010 | XSS injection in email field is sanitized", priority = 10)
    public void testXssInjectionSanitized() {
        // Alert handler — if alert fires, the test will catch it
        ((ChromeDriver) driver).executeScript("window.onbeforeunload = null;");
        loginPage.login("<script>alert('xss')</script>", VALID_PASS);

        try {
            Alert alert = new WebDriverWait(driver, Duration.ofSeconds(2))
                .until(ExpectedConditions.alertIsPresent());
            alert.dismiss();
            Assert.fail("XSS alert was triggered — vulnerability present!");
        } catch (TimeoutException e) {
            // No alert — XSS correctly blocked
            Assert.assertFalse(loginPage.isDashboard(), "XSS must not grant access");
        }
    }

    // ── TC-011: Logout ────────────────────────────────────────
    @Test(description = "TC-011 | User can log out successfully", priority = 11)
    public void testLogout() {
        loginPage.login(VALID_EMAIL, VALID_PASS);
        Assert.assertTrue(loginPage.isDashboard(), "Should be on dashboard");

        loginPage.clickLogout();
        Assert.assertTrue(loginPage.isOnLoginPage(), "Should redirect to login after logout");

        // Back navigation should not restore session
        driver.navigate().back();
        Assert.assertFalse(loginPage.isDashboard(), "Back navigation must not restore session");
    }

    // ── TC-012: Session expiry ────────────────────────────────
    @Test(description = "TC-012 | Expired session redirects to login", priority = 12)
    public void testSessionExpiry() {
        loginPage.login(VALID_EMAIL, VALID_PASS);
        Assert.assertTrue(loginPage.isDashboard(), "Should be on dashboard");

        // Simulate session expiry by deleting all cookies
        driver.manage().deleteAllCookies();
        driver.navigate().refresh();

        Assert.assertTrue(loginPage.isOnLoginPage(), "Expired session should redirect to login");
    }

    // ── TC-013: Password visibility toggle ────────────────────
    @Test(description = "TC-013 | Password visibility toggle works correctly", priority = 13)
    public void testPasswordVisibilityToggle() {
        loginPage.enterPassword(VALID_PASS);

        Assert.assertEquals(loginPage.getPasswordFieldType(), "password",
            "Password field should start as masked");

        loginPage.clickPasswordToggle();
        Assert.assertEquals(loginPage.getPasswordFieldType(), "text",
            "Password field should be unmasked after toggle");

        loginPage.clickPasswordToggle();
        Assert.assertEquals(loginPage.getPasswordFieldType(), "password",
            "Password field should be re-masked after second toggle");
    }

    // ── TC-014: Mobile viewport ───────────────────────────────
    @Test(description = "TC-014 | Login page renders on mobile viewport", priority = 14)
    public void testMobileViewport() {
        driver.manage().window().setSize(new Dimension(375, 812)); // iPhone 13
        loginPage.navigate();

        Assert.assertTrue(driver.findElement(By.id("email")).isDisplayed(), "Email field visible");
        Assert.assertTrue(driver.findElement(By.id("password")).isDisplayed(), "Password field visible");
        Assert.assertTrue(driver.findElement(By.cssSelector("button[type='submit']")).isDisplayed(),
            "Login button visible");

        Long scrollWidth  = (Long) ((JavascriptExecutor) driver)
            .executeScript("return document.body.scrollWidth;");
        Long clientWidth  = (Long) ((JavascriptExecutor) driver)
            .executeScript("return document.body.clientWidth;");
        Assert.assertTrue(scrollWidth <= clientWidth + 5,
            "No horizontal scroll on mobile. scrollWidth=" + scrollWidth + " clientWidth=" + clientWidth);
    }

    // ── TC-015: Page title ────────────────────────────────────
    @Test(description = "TC-015 | Login page has correct title", priority = 15)
    public void testPageTitle() {
        Assert.assertFalse(driver.getTitle().isEmpty(), "Page should have a title");
        Assert.assertTrue(driver.getTitle().toLowerCase().contains("login") ||
                          driver.getTitle().toLowerCase().contains("sign in"),
            "Page title should reference login/sign in. Got: " + driver.getTitle());
    }
}
