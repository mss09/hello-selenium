package com.example.selenium;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import io.github.bonigarcia.wdm.WebDriverManager;
import junit.framework.TestCase;

public class AirbnbSearchTest extends TestCase {

    private static final Path SCREENSHOT_DIR = Paths.get("target", "screenshots", "airbnb");

    public void testSearchStaysNearYelahankaBangalore() {
        WebDriverManager.chromedriver().setup();

        ChromeOptions options = new ChromeOptions();
        WebDriver driver = new ChromeDriver(options);

        try {
            WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(20));

            driver.manage().window().maximize();
            driver.get("https://www.airbnb.co.in/");
            waitForHomePageReady(driver, wait);
            saveScreenshot(driver, "01-home-page");

            dismissPopupsIfPresent(driver, wait);
            waitForHomePageReady(driver, wait);
            saveScreenshot(driver, "02-after-popup-handling");

            WebElement destinationInput = wait.until(
                ExpectedConditions.elementToBeClickable(
                    By.cssSelector("input[name='query'], input[placeholder*='Search destinations']")
                )
            );
            destinationInput.click();
            destinationInput.sendKeys("Yelahanka Bangalore");
            waitForSuggestionPanel(driver, wait);
            saveScreenshot(driver, "03-location-entered");

            selectLocationSuggestion(driver, wait);
            waitForSearchControlsReady(driver, wait);
            saveScreenshot(driver, "04-suggestion-selected");
            submitSearch(driver, wait);
            waitForResultsReady(driver, wait);
            saveScreenshot(driver, "05-search-submitted");

            waitForResultsReady(driver, wait);
            saveScreenshot(driver, "06-results-page");

            printFirstResult(driver, wait);

            String pageState = (driver.getTitle() + " " + driver.getCurrentUrl()).toLowerCase(Locale.ENGLISH);
            assertTrue(pageState.contains("yelahanka") || pageState.contains("bangalore") || pageState.contains("bengaluru"));
        } finally {
            driver.quit();
        }
    }

    private void selectLocationSuggestion(WebDriver driver, WebDriverWait wait) {
        List<By> suggestionLocators = Arrays.asList(
            By.cssSelector("[data-testid='option-0']"),
            By.cssSelector("[id^='bigsearch-query-location-suggestion-']"),
            By.xpath("//div[@role='option'][1]"),
            By.xpath("//div[contains(@data-testid,'option')][1]")
        );

        for (By locator : suggestionLocators) {
            try {
                WebElement suggestion = wait.until(ExpectedConditions.elementToBeClickable(locator));
                suggestion.click();
                return;
            } catch (TimeoutException ignored) {
                // Try the next suggestion pattern.
            }
        }

        WebElement destinationInput = driver.findElement(
            By.cssSelector("input[name='query'], input[placeholder*='Search destinations']")
        );
        destinationInput.sendKeys(Keys.ENTER);
    }

    private void submitSearch(WebDriver driver, WebDriverWait wait) {
        List<By> searchButtonLocators = Arrays.asList(
            By.cssSelector("[data-testid='structured-search-input-search-button']"),
            By.xpath("//button[@type='submit']"),
            By.xpath("//button[.//span[normalize-space()='Search']]")
        );

        for (By locator : searchButtonLocators) {
            try {
                WebElement searchButton = wait.until(ExpectedConditions.elementToBeClickable(locator));
                searchButton.click();
                return;
            } catch (TimeoutException ignored) {
                // Try the next search button variant.
            }
        }

        driver.findElement(By.tagName("body")).sendKeys(Keys.ENTER);
    }

    private void dismissPopupsIfPresent(WebDriver driver, WebDriverWait wait) {
        List<By> popupLocators = Arrays.asList(
            By.xpath("//button[@aria-label='Close']"),
            By.xpath("//button[normalize-space()='Close']"),
            By.xpath("//button[normalize-space()='Dismiss']"),
            By.xpath("//div[@role='dialog']//button[contains(@aria-label,'close')]")
        );

        for (By locator : popupLocators) {
            try {
                WebElement popupButton = new WebDriverWait(driver, Duration.ofSeconds(3))
                    .until(ExpectedConditions.elementToBeClickable(locator));
                popupButton.click();
                return;
            } catch (TimeoutException ignored) {
                // No popup for this locator.
            } catch (NoSuchElementException ignored) {
                // Continue scanning known popup selectors.
            }
        }
    }

    private void printFirstResult(WebDriver driver, WebDriverWait wait) {
        List<By> resultLocators = Arrays.asList(
            By.cssSelector("[data-testid='card-container']"),
            By.cssSelector("[itemprop='itemListElement']"),
            By.xpath("//div[contains(@itemprop,'itemListElement')]")
        );

        for (By locator : resultLocators) {
            try {
                WebElement firstResult = wait.until(
                    ExpectedConditions.visibilityOfElementLocated(locator)
                );
                String text = firstResult.getText().trim();
                String href = "";

                List<WebElement> links = firstResult.findElements(By.xpath(".//a[@href]"));
                if (!links.isEmpty()) {
                    href = links.get(0).getAttribute("href");
                }

                System.out.println("First Airbnb result:");
                System.out.println(text.isEmpty() ? "(no visible text captured)" : text);
                if (!href.isEmpty()) {
                    System.out.println("Link: " + href);
                }
                return;
            } catch (TimeoutException ignored) {
                // Try the next result container pattern.
            }
        }

        System.out.println("First Airbnb result could not be located.");
    }

    private void waitForHomePageReady(WebDriver driver, WebDriverWait wait) {
        wait.until(ExpectedConditions.visibilityOfElementLocated(
            By.cssSelector("input[name='query'], input[placeholder*='Search destinations']")
        ));
        waitForSkeletonsToDisappear(driver, wait);
    }

    private void waitForSuggestionPanel(WebDriver driver, WebDriverWait wait) {
        wait.until(ExpectedConditions.or(
            ExpectedConditions.visibilityOfElementLocated(By.cssSelector("[data-testid='option-0']")),
            ExpectedConditions.visibilityOfElementLocated(By.cssSelector("[id^='bigsearch-query-location-suggestion-']")),
            ExpectedConditions.visibilityOfElementLocated(By.xpath("//div[@role='option'][1]"))
        ));
        waitForSkeletonsToDisappear(driver, wait);
    }

    private void waitForSearchControlsReady(WebDriver driver, WebDriverWait wait) {
        wait.until(ExpectedConditions.or(
            ExpectedConditions.elementToBeClickable(By.cssSelector("[data-testid='structured-search-input-search-button']")),
            ExpectedConditions.elementToBeClickable(By.xpath("//button[@type='submit']"))
        ));
        waitForSkeletonsToDisappear(driver, wait);
    }

    private void waitForResultsReady(WebDriver driver, WebDriverWait wait) {
        wait.until(ExpectedConditions.or(
            ExpectedConditions.urlContains("/s/"),
            ExpectedConditions.presenceOfElementLocated(By.cssSelector("[data-testid='card-container']")),
            ExpectedConditions.presenceOfElementLocated(By.cssSelector("[itemprop='itemListElement']"))
        ));
        waitForSkeletonsToDisappear(driver, wait);
    }

    private void waitForSkeletonsToDisappear(WebDriver driver, WebDriverWait wait) {
        List<By> skeletonLocators = Arrays.asList(
            By.cssSelector("[aria-busy='true']"),
            By.cssSelector("[data-testid*='skeleton']"),
            By.cssSelector("[class*='skeleton']"),
            By.cssSelector("[class*='loading']")
        );

        for (By locator : skeletonLocators) {
            try {
                wait.until(ExpectedConditions.numberOfElementsToBe(locator, 0));
            } catch (TimeoutException ignored) {
                // Airbnb often changes loading markup; continue with the ready-state checks already satisfied.
            }
        }
    }

    private void saveScreenshot(WebDriver driver, String stepName) {
        try {
            Files.createDirectories(SCREENSHOT_DIR);
            Path destination = SCREENSHOT_DIR.resolve(stepName + ".png");
            Path source = ((TakesScreenshot) driver).getScreenshotAs(OutputType.FILE).toPath();
            Files.copy(source, destination, StandardCopyOption.REPLACE_EXISTING);
            System.out.println("Screenshot saved: " + destination.toAbsolutePath());
        } catch (IOException e) {
            throw new RuntimeException("Unable to save screenshot for step: " + stepName, e);
        }
    }
}
