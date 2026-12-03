package websocket.messages;

public class ErrorMessage extends ServerMessage{
    public String errorMessage;
    public enum ErrType{
        SERVER,
        USER_BAD_DATA,
        USER_BAD_ID,
        USER_BAD_AUTH
    }
    public ErrType errType;
    public ErrorMessage(ServerMessageType type, String errorText, ErrType errType) {
        super(type);
        this.errorMessage = errorText;
        this.errType = errType;
    }
}
