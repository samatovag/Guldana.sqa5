package tests;

import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.ExtentTest;
import com.aventstack.extentreports.reporter.ExtentSparkReporter;
import io.github.bonigarcia.wdm.WebDriverManager;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.*;
import org.openqa.selenium.chrome.ChromeDriver;
import org.testng.Assert;
import org.testng.ITestResult;
import org.testng.annotations.*;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class SauceDemoTests {

    WebDriver driver;
    private static final Logger log = LogManager.getLogger(SauceDemoTests.class);

    static ExtentReports extent;
    ExtentTest test;

    @BeforeSuite
    public void setupReport() {
        ExtentSparkReporter reporter = new ExtentSparkReporter("reports/ExtentReport.html");
        extent = new ExtentReports();
        extent.attachReporter(reporter);
    }

    @BeforeMethod
    public void setUp() {
        log.info("===== TEST START =====");

        WebDriverManager.chromedriver().setup();
        driver = new ChromeDriver();

        driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(5));
        driver.manage().window().maximize();

        driver.get("https://www.saucedemo.com/");
        log.info("Opened SauceDemo website");
    }

    @AfterMethod
    public void tearDown(ITestResult result) {
        try {
            if (result.getStatus() == ITestResult.FAILURE) {
                log.error("TEST FAILED: " + result.getName());

                String screenshotPath = takeScreenshot(result.getName());
                test.fail("Test Failed. Screenshot attached.");
                test.addScreenCaptureFromPath(screenshotPath);
            } else if (result.getStatus() == ITestResult.SUCCESS) {
                log.info("TEST PASSED: " + result.getName());
                test.pass("Test Passed");
            } else {
                log.warn("TEST SKIPPED: " + result.getName());
                test.skip("Test Skipped");
            }
        } catch (Exception e) {
            log.error("Error in tearDown: " + e.getMessage());
        } finally {
            if (driver != null) {
                driver.quit();
                log.info("Browser closed");
            }
            log.info("===== TEST END =====");
        }
    }

    @AfterSuite
    public void flushReport() {
        extent.flush();
    }

    // ---------- Helper Methods ----------
    private void login(String username, String password) {
        log.info("Typing username and password");

        driver.findElement(By.id("user-name")).sendKeys(username);
        driver.findElement(By.id("password")).sendKeys(password);

        driver.findElement(By.id("login-button")).click();
        log.info("Clicked login button");
    }

    private String takeScreenshot(String testName) throws Exception {
        File src = ((TakesScreenshot) driver).getScreenshotAs(OutputType.FILE);

        String time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        String fileName = testName + "_" + time + ".png";

        Path destination = Path.of("screenshots", fileName);
        Files.createDirectories(destination.getParent());
        Files.copy(src.toPath(), destination);

        log.info("Screenshot saved: " + destination);
        return destination.toString();
    }

    // ---------- TEST CASE 1: Successful Login ----------
    @Test
    public void testSuccessfulLogin() {
        test = extent.createTest("TC1 - Successful Login");

        test.info("Step 1: Login with valid credentials");
        login("standard_user", "secret_sauce");

        test.info("Expected: User should see Products page");
        String currentUrl = driver.getCurrentUrl();

        Assert.assertTrue(currentUrl.contains("inventory"), "Login failed - inventory page not opened");
        test.pass("Actual: Inventory page opened successfully");
    }

    // ---------- TEST CASE 2: Negative Login ----------
    @Test
    public void testInvalidLogin() {
        test = extent.createTest("TC2 - Invalid Login");

        test.info("Step 1: Login with invalid password");
        login("standard_user", "wrong_password");

        test.info("Expected: Error message should appear");
        WebElement error = driver.findElement(By.cssSelector("h3[data-test='error']"));

        Assert.assertTrue(error.isDisplayed(), "Error message not displayed");
        test.pass("Actual: Error message displayed successfully");
    }

    // ---------- TEST CASE 3: Add to Cart + Checkout ----------
    @Test
    public void testAddToCartAndCheckout() {
        test = extent.createTest("TC3 - Add to Cart and Checkout");

        test.info("Step 1: Login");
        login("standard_user", "secret_sauce");

        test.info("Step 2: Add item to cart");
        driver.findElement(By.id("add-to-cart-sauce-labs-backpack")).click();

        test.info("Step 3: Open cart");
        driver.findElement(By.className("shopping_cart_link")).click();

        test.info("Step 4: Click Checkout");
        driver.findElement(By.id("checkout")).click();

        test.info("Step 5: Fill user info");
        driver.findElement(By.id("first-name")).sendKeys("Test");
        driver.findElement(By.id("last-name")).sendKeys("User");
        driver.findElement(By.id("postal-code")).sendKeys("010000");

        test.info("Step 6: Continue");
        driver.findElement(By.id("continue")).click();

        test.info("Expected: Checkout overview page should open");
        Assert.assertTrue(driver.getCurrentUrl().contains("checkout-step-two"),
                "Checkout overview page not opened");

        test.pass("Actual: Checkout overview page opened successfully");
    }
}

