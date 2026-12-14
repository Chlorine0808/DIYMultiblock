package chlorine.diymultiblock.common.tile;

import chlorine.diymultiblock.api.recipe.error.ErrorReason;
import chlorine.diymultiblock.api.text.LangText;

/**
 * Why the machine is not making progress, and the text that fills the reason's {@code %s}.
 * <p>
 * The text stays keys and arguments: the client that shows it puts it into words.
 */
public final class ProcessErrorState {

    private ErrorReason reason = ErrorReason.NONE;
    private LangText detail = null;

    public ErrorReason getReason() {
        return reason;
    }

    public LangText getDetail() {
        return detail;
    }

    public void set(ErrorReason reason) {
        set(reason, null);
    }

    public void set(ErrorReason reason, LangText detail) {
        this.reason = reason;
        this.detail = detail;
    }

    public void setDetail(LangText detail) {
        this.detail = detail;
    }
}
