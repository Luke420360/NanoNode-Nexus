package com.example.nanonodenexus.Components;

import com.almasb.fxgl.entity.component.Component;
import com.example.nanonodenexus.ui.SpriteView;

/** Lässt ein Objekt sanft schweben. */
public class HoverComponent extends Component {

    private final SpriteView view;
    private double time;

    public HoverComponent(SpriteView view) {
        this.view = view;
    }

    @Override
    public void onUpdate(double tpf) {
        time += tpf;
        view.setOffset(0, Math.sin(time * 2.4) * 3);
    }
}
