# RabbitMQ Setup for WebSocket Chat Application

This application uses **STOMP over WebSocket** with **RabbitMQ** as the message broker for scalable, distributed messaging.

## Prerequisites

1. **RabbitMQ Server** - Install RabbitMQ on your system
   - macOS: `brew install rabbitmq`
   - Linux: `sudo apt-get install rabbitmq-server` (Ubuntu/Debian)
   - Windows: Download from https://www.rabbitmq.com/download.html

2. **Enable STOMP Plugin** - RabbitMQ STOMP plugin must be enabled
   ```bash
   rabbitmq-plugins enable rabbitmq_stomp
   ```

3. **Start RabbitMQ Server**
   ```bash
   rabbitmq-server
   # or on macOS with Homebrew:
   brew services start rabbitmq
   ```

## Configuration

The application is configured to connect to RabbitMQ STOMP relay at:
- **Host**: `localhost` (default)
- **STOMP Port**: `61613` (default STOMP port)
- **AMQP Port**: `5672` (default AMQP port)

You can modify these settings in `src/main/resources/application.properties`:

```properties
spring.rabbitmq.host=localhost
spring.rabbitmq.port=5672
spring.rabbitmq.username=guest
spring.rabbitmq.password=guest

spring.websocket.stomp.relay.host=localhost
spring.websocket.stomp.relay.port=61613
```

## Architecture

### Before (Direct WebSocket)
- Single application instance
- Direct WebSocket connections
- No horizontal scaling capability

### After (STOMP + RabbitMQ)
- Multiple application instances can run
- Messages distributed via RabbitMQ
- Horizontal scaling support
- Persistent message queuing
- Better fault tolerance

## How It Works

1. **Client Connection**: Clients connect via SockJS to `/ws` endpoint
2. **STOMP Protocol**: Messages use STOMP protocol over WebSocket
3. **Message Routing**:
   - Clients send messages to `/app/chat`
   - Server broadcasts to `/topic/chat` via RabbitMQ
   - All connected clients receive messages through RabbitMQ
4. **Scalability**: Multiple Spring Boot instances can share the same RabbitMQ broker

## Running the Application

1. **Start RabbitMQ** (if not already running)
   ```bash
   rabbitmq-server
   ```

2. **Verify STOMP Plugin is Enabled**
   ```bash
   rabbitmq-plugins list
   ```
   You should see `[E] rabbitmq_stomp` in the list

3. **Run the Application**
   ```bash
   ./gradlew bootRun
   ```

4. **Access the Chat Interface**
   - Open browser to `http://localhost:8080`
   - Multiple browser tabs/windows = multiple clients
   - Messages will be distributed via RabbitMQ

## Testing Scalability

To test horizontal scaling:

1. **Start Multiple Application Instances**
   ```bash
   # Terminal 1
   ./gradlew bootRun --args='--server.port=8080'
   
   # Terminal 2
   ./gradlew bootRun --args='--server.port=8081'
   ```

2. **Use a Load Balancer** (nginx, HAProxy, etc.) to distribute connections

3. **All instances share the same RabbitMQ broker**, so messages are distributed across all instances

## Troubleshooting

### Connection Issues

1. **Check RabbitMQ is Running**
   ```bash
   rabbitmqctl status
   ```

2. **Verify STOMP Plugin**
   ```bash
   rabbitmq-plugins list | grep stomp
   ```

3. **Check Ports**
   - STOMP: `61613` should be open
   - AMQP: `5672` should be open
   - Management UI: `15672` (optional)

4. **View RabbitMQ Management UI** (optional)
   - Enable management plugin: `rabbitmq-plugins enable rabbitmq_management`
   - Access at: `http://localhost:15672`
   - Default credentials: `guest` / `guest`

### Common Errors

- **"Connection refused"**: RabbitMQ not running or STOMP plugin not enabled
- **"Authentication failed"**: Check username/password in `application.properties`
- **"Port already in use"**: Another application is using port 61613

## Production Considerations

1. **Security**: Change default `guest` credentials
2. **CORS**: Update `setAllowedOriginPatterns("*")` in `WebSocketConfig.java` to specific origins
3. **RabbitMQ Clustering**: Set up RabbitMQ cluster for high availability
4. **SSL/TLS**: Enable STOMP over SSL for production
5. **Monitoring**: Use RabbitMQ Management UI or monitoring tools

