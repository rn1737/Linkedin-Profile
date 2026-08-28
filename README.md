# LinkedIn Profile REST API (Java 21 + Spring Boot)

> Production-ready, reverse-engineered REST API that accepts a LinkedIn profile URL and retrieves comprehensive profile details via direct HTTP communication with LinkedIn endpoints — **with zero browser automation**.

---

## Table of Contents

- [Project Overview](#project-overview)
- [Tech Stack](#tech-stack)
- [Architecture](#architecture)
- [Why No Browser](#why-no-browser)
- [Reverse Engineering Approach](#reverse-engineering-approach)
- [Getting Started & Setup](#getting-started--setup)
- [Environment Variables](#environment-variables)
- [API Documentation](#api-documentation)
- [Error Handling](#error-handling)
- [Testing](#testing)
- [Deployment (Vercel)](#deployment-vercel)
- [Known Limitations](#known-limitations)

---

## Project Overview

The **LinkedIn Profile REST API** is an enterprise-grade backend service built in **Java 21** and **Spring Boot 3**. It exposes an endpoint (`POST /api/linkedin/profile`) that takes a public LinkedIn profile URL (e.g., `https://www.linkedin.com/in/satyanadella/`), validates the input, extracts the vanity identifier, and queries LinkedIn's internal HTTP endpoints directly to assemble and normalize profile information into clean, strongly typed JSON.

### Key Data Extracted (when available):
* Full Name, First Name, Last Name
* Headline & Current Position
* Geographic Location
* About / Summary
* Profile Picture & Background Image (resolved to high-resolution CDN URLs)
* Experience history (Title, Company, Location, Date ranges, Description)
* Education history (School, Degree, Field of study, Date ranges)
* Skills
* Certifications & Licenses (Authority, License number, Verification URL)
* Languages & Proficiencies

---

## Tech Stack

* **Java 21**: Utilizing modern Java language features (records, pattern matching, virtual threads compatibility).
* **Spring Boot 3.3.x**: Enterprise web framework (`spring-boot-starter-web`, `spring-boot-starter-validation`, `spring-boot-starter-actuator`).
* **Spring Web / REST API**: Declarative controllers and Spring's modern, fluent `RestClient` for direct HTTP communication.
* **Maven**: Dependency management and build lifecycle.
* **Jackson Databind**: High-performance JSON parsing, schema extraction, and serialization.
* **JUnit 5 + Mockito**: Comprehensive unit, mock, and slice testing.
* **Spring Boot Test**: Testing with `@WebMvcTest` and `MockRestServiceServer`.
* **Vercel**: Public HTTPS deployment using Vercel Fluid Compute containerization (`Dockerfile.vercel`).

---

## Architecture

```text
Client / Frontend
       │
       ▼  HTTP POST /api/linkedin/profile
Spring Boot REST API (LinkedInProfileController)
       │
       ▼  Input Validation & Canonicalization (LinkedInUrlValidator)
LinkedIn Profile Service (LinkedInProfileService)
       │
       ▼  Direct HTTP Requests (RestClient with Session Headers)
LinkedIn API Client (LinkedInApiClient)
       │
       ▼  Reverse-Engineered Voyager & Dash Endpoints (NO Browser)
LinkedIn Internal Services
  ├─ 1. /voyager/api/identity/dash/profiles (FullProfileWithEntities)
  ├─ 2. /voyager/api/identity/profiles/{vanity}/profileView (Fallback)
  └─ 3. /in/{vanity}/ (Embedded JSON Fallback)
       │
       ▼  Raw JSON Response
Response Parser & Normalizer (LinkedInProfileMapper)
       │
       ▼  Structured DTO Assembly
Structured JSON Response (ProfileDto)
```

---

## Why No Browser

Traditional scraping approaches rely on heavy browser automation frameworks (such as Selenium, Puppeteer, Playwright, or headless Chrome/Chromium). While easy to prototype, browser-based scrapers suffer from severe drawbacks in production:

1. **Resource Heavy**: Spawning a headless Chromium process consumes 300MB–800MB of RAM per instance, leading to memory exhaustion and severe scalability bottlenecks.
2. **Slow Latency**: Rendering a full webpage DOM, executing JavaScript bundles, and waiting for network idle takes 4–15 seconds per request.
3. **Fragile DOM Dependencies**: CSS class changes and DOM tree rearrangements break scrapers frequently.
4. **Platform Incompatibility**: Serverless environments (such as Vercel, AWS Lambda, Cloud Run) impose strict image size limits and execution constraints where headless browsers frequently crash or fail.

**Our Solution**: Direct HTTP API communication using Spring Boot's modern `RestClient`. By reverse-engineering LinkedIn's internal Voyager and Dash REST/JSON protocols, our backend makes lightweight HTTP GET requests, receiving pure JSON payloads in 200–600ms while using minimal memory.

---

## Reverse Engineering Approach

LinkedIn's web and mobile applications communicate with an internal service-oriented platform known as **Voyager** (powered by LinkedIn's **Rest.li** framework).

1. **Endpoint Identification**:
   * **Voyager Dash Profile**: `GET /voyager/api/identity/dash/profiles?q=memberIdentity&memberIdentity={vanity}&decorationId=com.linkedin.voyager.dash.deco.identity.profile.FullProfileWithEntities-35`
   * **Legacy ProfileView**: `GET /voyager/api/identity/profiles/{vanity}/profileView`
   * **Authenticated Profile Payload**: Direct `GET /in/{vanity}/` with authenticated cookies containing embedded Voyager data inside `<code>` tags.

2. **Protocol Headers**:
   * `x-restli-protocol-version: 2.0.0`: Tells LinkedIn's Rest.li gateway to serialize in the modern 2.0 protocol.
   * `x-li-lang: en_US`: Ensures consistent localization across section headers.
   * `csrf-token`: Extracted from the `JSESSIONID` cookie (with surrounding double-quotes stripped). LinkedIn uses this to protect against CSRF attacks.
   * `Cookie`: `li_at={token}; JSESSIONID="{csrf}";`
   * `Accept`: `application/vnd.linkedin.normalized+json+2.1, application/json`

3. **Data Normalization (Jackson)**:
   * LinkedIn returns normalized entities in an `included` array where each entity has a `$type` identifier (e.g. `com.linkedin.voyager.dash.identity.profile.Profile`, `Position`, `Education`, `Skill`, `Certification`, `Language`).
   * Image URLs are provided as vector objects with a `rootUrl` and resolution artifacts (`fileIdentifyingUrlPathSegment`). The mapper automatically reconstructs high-resolution CDN image URLs.

---

## Getting Started & Setup

### Prerequisites

* **Java 21** (JDK 21 or later)
* **Maven 3.8+**
* (Optional) **Docker**

### 1. Clone the Repository

```bash
git clone https://github.com/<your-username>/linkedin-profile-api.git
cd linkedin-profile-api
```

### 2. Configure Credentials

Copy the example environment file:

```bash
cp .env.example .env
```

Retrieve your LinkedIn session credentials from your browser:
1. Open [LinkedIn](https://www.linkedin.com) in your browser and log in.
2. Open **Developer Tools** (`F12` or `Cmd + Option + I`) -> **Application** (or **Storage**) -> **Cookies** -> `https://www.linkedin.com`.
3. Locate `li_at` and `JSESSIONID`.
4. Add them to `.env` or export them as environment variables:

```bash
export LINKEDIN_LI_AT="your_li_at_cookie_here"
export LINKEDIN_JSESSIONID="ajax:your_jsessionid_here"
```

### 3. Build & Run Locally

Using Maven:

```bash
mvn clean package
java -jar target/linkedin-profile-api-1.0.0.jar
```

Or using Spring Boot Maven plugin:

```bash
mvn spring-boot:run
```

The API will start on `http://localhost:8080`.

---

## Environment Variables

| Variable | Description | Default / Example |
| :--- | :--- | :--- |
| `LINKEDIN_LI_AT` | LinkedIn authentication session cookie | `AQED...` |
| `LINKEDIN_JSESSIONID` | LinkedIn CSRF session token | `"ajax:1234567890"` |
| `LINKEDIN_COOKIE` | Full Cookie header string (alternative) | `li_at=...; JSESSIONID=...` |
| `PORT` | HTTP port for application server | `8080` |
| `LINKEDIN_USER_AGENT` | Custom User-Agent header | Modern macOS Chrome UA |

---

## API Documentation

### 1. Health Check

```http
GET /health
GET /
```

**Response (`200 OK`)**:
```json
{
  "status": "UP",
  "service": "LinkedIn Profile REST API",
  "version": "1.0.0",
  "runtime": "Java 21 / Spring Boot 3.3.4",
  "timestamp": "2026-08-27T16:30:00Z"
}
```

---

### 2. Fetch LinkedIn Profile

```http
POST /api/linkedin/profile
Content-Type: application/json
```

#### Request Body
```json
{
  "profileUrl": "https://www.linkedin.com/in/satyanadella/"
}
```

#### Successful Response (`200 OK`)
```json
{
  "success": true,
  "profile": {
    "url": "https://www.linkedin.com/in/satyanadella/",
    "name": "Satya Nadella",
    "firstName": "Satya",
    "lastName": "Nadella",
    "headline": "Chairman and CEO at Microsoft",
    "location": "Greater Seattle Area",
    "about": "Satya Nadella is Chairman and Chief Executive Officer of Microsoft.",
    "profileImage": "https://media.licdn.com/dms/image/v2/D5603AQ/profile-displayphoto-shrink_800_800/0/12345?e=123",
    "backgroundImage": "https://media.licdn.com/dms/image/v2/D5603AQ/profile-displaybackgroundimage-shrink_1000_500/0/67890?e=123",
    "currentPosition": "Chairman and CEO at Microsoft",
    "experience": [
      {
        "title": "Chairman and CEO",
        "company": "Microsoft",
        "location": "Redmond, Washington",
        "startDate": "Feb 2014",
        "endDate": "Present",
        "description": "Leading Microsoft into the new era of AI."
      }
    ],
    "education": [
      {
        "school": "The University of Chicago Booth School of Business",
        "degree": "Master of Business Administration (MBA)",
        "fieldOfStudy": "Business",
        "startDate": "1995",
        "endDate": "1997",
        "description": "Concentrations in Strategy and Finance"
      }
    ],
    "skills": [
      { "name": "Cloud Computing" },
      { "name": "Enterprise Software" },
      { "name": "Strategic Leadership" }
    ],
    "certifications": [
      {
        "name": "Certified Cloud Architect",
        "authority": "Microsoft Learn",
        "licenseNumber": "MS-998877",
        "url": "https://learn.microsoft.com/credentials/cert-1"
      }
    ],
    "languages": [
      { "name": "English", "proficiency": "NATIVE_OR_BILINGUAL" },
      { "name": "Telugu", "proficiency": "NATIVE_OR_BILINGUAL" }
    ]
  }
}
```

#### cURL Example

```bash
curl -X POST http://localhost:8080/api/linkedin/profile \
  -H "Content-Type: application/json" \
  -d '{"profileUrl": "https://www.linkedin.com/in/satyanadella/"}'
```

---

## Error Handling

All errors follow a unified, predictable JSON contract. Sensitive details, stack traces, and internal credentials are never exposed.

```json
{
  "success": false,
  "error": {
    "code": "INVALID_URL",
    "message": "URL host must be a valid LinkedIn domain (e.g. linkedin.com or www.linkedin.com)."
  }
}
```

| HTTP Status | Error Code | Cause |
| :--- | :--- | :--- |
| `400 Bad Request` | `INVALID_URL` | Malformed, non-LinkedIn, or non-profile URL |
| `400 Bad Request` | `INVALID_REQUEST` | Missing or blank request body / fields |
| `401 Unauthorized` | `AUTHENTICATION_FAILED` | LinkedIn session expired or credentials invalid |
| `403 Forbidden` | `ACCESS_FORBIDDEN` | LinkedIn account restricted or checkpoint triggered |
| `404 Not Found` | `PROFILE_NOT_FOUND` | Profile vanity does not exist or was deleted |
| `429 Too Many Requests` | `RATE_LIMITED` | Upstream LinkedIn request rate limit exceeded |
| `502 Bad Gateway` | `UPSTREAM_ERROR` | Upstream LinkedIn server error or network failure |
| `500 Internal Server Error`| `INTERNAL_SERVER_ERROR` | Unexpected internal exception |

---

## Testing

The project includes an extensive automated test suite covering URL validation, response mapping, controller status codes, client mock server interactions, and error handling:

* **Unit Tests**: `LinkedInUrlValidatorTest`, `LinkedInProfileMapperTest`, `GlobalExceptionHandlerTest`
* **Mock Tests**: `LinkedInProfileServiceTest` (Mockito), `LinkedInApiClientTest` (Spring `MockRestServiceServer`)
* **Slice Tests**: `LinkedInProfileControllerTest` (`@WebMvcTest`)

To run all automated tests:

```bash
mvn clean test
```

To package the application:

```bash
mvn clean package
```

---

## Deployment (Vercel)

The application is configured for deployment to Vercel via **Vercel Fluid Compute** using `Dockerfile.vercel`:

1. **Multi-Stage Build**: Builds the fat JAR with Maven and OpenJDK 21 in stage 1, and runs it on a minimal `eclipse-temurin:21-jre-alpine` image in stage 2.
2. **Dynamic Port**: The container automatically binds to the `$PORT` environment variable assigned by Vercel.

### Deploying via Vercel CLI

```bash
# Login to Vercel
npx vercel login

# Deploy
npx vercel --prod
```

Set your environment variables in the Vercel dashboard:
* `LINKEDIN_LI_AT`
* `LINKEDIN_JSESSIONID`

---

## Known Limitations

1. **Private/Undocumented API Surface**: LinkedIn's Voyager endpoints and `decorationId` parameters are internal and subject to change without notice.
2. **Authentication & Session Lifespan**: LinkedIn session cookies (`li_at` and `JSESSIONID`) expire periodically and must be refreshed.
3. **Privacy & Network Visibility**: Available profile fields depend on the account's privacy settings and relationship degree relative to the authenticated session account.
4. **Anti-Abuse Controls**: Excessive rapid requests can trigger LinkedIn security checkpoints (CAPTCHA / 2FA). Back off when `429 RATE_LIMITED` is received.
