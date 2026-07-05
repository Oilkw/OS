

package pryaniki.events.api.events.render;

import pryaniki.events.api.events.Event;

public class TextFactoryEvent
implements Event {
    private String text;

    public void replaceText(String protect, String replaced) {
        if (this.text == null || this.text.isEmpty() || protect == null || protect.isEmpty()) {
            return;
        }
        if (this.text.contains(protect)) {
            this.text = this.text.replace(protect, replaced);
        }
    }

    public void setText(String text) {
        this.text = text;
    }

    public String getText() {
        return this.text;
    }

    public TextFactoryEvent(String text) {
        this.text = text;
    }
}


