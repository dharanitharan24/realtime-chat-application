# Chat Application

A real-time chat application built with Spring Boot, WebSockets, and Spring Security.

## Features

- Real-time bi-directional communication using WebSockets (STOMP)
- User authentication with Spring Security
- Message encryption for privacy
- Online/offline status tracking
- Message seen status indicators
- Image sharing support
- Modern, responsive UI

## Technology Stack

- Java 11+
- Spring Boot 3.2.0
- Spring WebSocket (STOMP)
- Spring Security
- HTML5, CSS3, JavaScript
- SockJS and STOMP.js

## Running the Application

1. Make sure you have Java 11+ and Maven installed
2. Navigate to the project directory
3. Run: `mvn spring-boot:run`
4. Open your browser and navigate to `http://localhost:8080`
5. Register a new user or login with existing credentials

## Usage

1. **Registration**: Create a new account with a username and password
2. **Login**: Authenticate with your credentials
3. **Chat**: Send messages, share images, and see who's online
4. **Status**: Messages show seen status and users show online/offline status

## Project Structure

```
src/
├── main/
│   ├── java/com/chat/
│   │   ├── ChatApplication.java
│   │   ├── config/
│   │   ├── controller/
│   │   ├── model/
│   │   └── service/
│   └── resources/
│       ├── static/
│       └── application.properties
```


