package ru.alarmtrade.specmp.feature.mountassistantv2.testing

import ru.alarmtrade.specmp.feature.mountassistant.domain.model.AssistantCapability
import ru.alarmtrade.specmp.feature.mountassistant.domain.model.AssistantTransport
import ru.alarmtrade.specmp.feature.mountassistant.domain.model.CanFacts
import ru.alarmtrade.specmp.feature.mountassistant.domain.model.DeviceFacts

internal val testFacts = DeviceFacts(
    systemId = 77,
    title = "DX4G  77",
    firmwareVersion = "3.56",
    transport = AssistantTransport.BLE,
    capabilities = AssistantCapability.entries.toSet(),
    can = CanFacts(factory = false, code = "1234", version = "12.05"),
    online = true,
    productSearch = true,
)
