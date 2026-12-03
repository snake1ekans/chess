package websocket.messages;

public class ErrorMessage extends ServerMessage{
    public String errorMessage;
    public enum ERR_TYPE{
        SERVER,
        USER_BAD_DATA,
        USER_BAD_ID,
        USER_BAD_AUTH
    }
    public ERR_TYPE errType;
    public ErrorMessage(ServerMessageType type, String errorText, ERR_TYPE errType) {
        super(type);
        this.errorMessage = errorText;
        this.errType = errType;
    }
}
