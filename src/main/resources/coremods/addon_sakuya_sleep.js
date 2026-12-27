// Time Stop 1.1.0 moves Minecraft.tick's body (including NEW InBedChatScreen)
// into sakuya$simulationTick. Keep Addon+'s original selector and injection count.
function initializeCoreMod() {
    return {
        changed_synergy_addon_sakuya_sleep: {
            target: { type: 'CLASS', name: 'net.foxyas.changedaddon.mixins.client.MinecraftMixin' },
            transformer: function (node) {
                for (var i = 0; i < node.methods.size(); i++) {
                    var method = node.methods.get(i);
                    if (method.name !== 'stopSettingSleepScreenWhenCuddling' || !method.visibleAnnotations) continue;
                    for (var j = 0; j < method.visibleAnnotations.size(); j++) {
                        var annotation = method.visibleAnnotations.get(j);
                        if (annotation.desc !== 'Lcom/llamalad7/mixinextras/injector/wrapoperation/WrapOperation;') continue;
                        var values = annotation.values;
                        for (var k = 0; k < values.size(); k += 2) {
                            if (values.get(k) !== 'method') continue;
                            var targets = values.get(k + 1);
                            if (targets.size() === 1 && targets.get(0) === 'tick') {
                                targets.add('sakuya$simulationTick()V');
                            }
                        }
                    }
                }
                return node;
            }
        }
    };
}
