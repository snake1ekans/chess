package websocket.messages;

public class NotificationMessage extends ServerMessage {
    String messageText;
    public NotificationMessage(ServerMessageType type, String messageText) {
        super(type);
        this.messageText = messageText;
    }
}
