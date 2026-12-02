package websocket.messages;

public class ErrorMessage extends ServerMessage{
    public String errorText;
    public enum ERR_TYPE{
        SERVER,
        USER_BAD_DATA,
    }
    public ERR_TYPE errType;
    public ErrorMessage(ServerMessageType type, String errorText, ERR_TYPE errType) {
        super(type);
        this.errorText = errorText;
        this.errType = errType;
    }
}
