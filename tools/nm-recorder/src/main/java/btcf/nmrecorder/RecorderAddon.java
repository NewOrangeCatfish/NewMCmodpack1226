package btcf.nmrecorder;

import api.BTWAddon;

public class RecorderAddon extends BTWAddon {
    @Override
    public void initialize() {
        Recorder.open();
        this.registerAddonCommand(new RecCommand());
    }
}
