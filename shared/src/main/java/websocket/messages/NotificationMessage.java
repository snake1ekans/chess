package websocket.messages;

public class NotificationMessage extends ServerMessage {
    public String messageText;
    public NotificationMessage(ServerMessageType type, String messageText) {
        super(type);
        this.messageText = messageText;
    }
}
