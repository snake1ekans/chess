package websocket.messages;

public class NotificationMessage extends ServerMessage {
    public String message;
    public NotificationMessage(ServerMessageType type, String messageText) {
        super(type);
        this.message = messageText;
    }
}
