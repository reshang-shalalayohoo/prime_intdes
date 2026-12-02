package com.wharzc.prime.farmer

import android.annotation.SuppressLint
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.wharzc.prime.theme.*
import java.util.Locale

private enum class MapLayerType(val label: String, val jsKey: String) {
    STREET("Street", "street"),
    SATELLITE("Satellite", "satellite"),
    TERRAIN("Terrain", "terrain")
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun FarmerLeafletMap(
    latitude: Double,
    longitude: Double,
    locationName: String,
    deviceId: String = "PrimeNode1",
    modifier: Modifier = Modifier
) {
    // Verified geographical coordinates for Barangay Villapagasa, Bansud, Oriental Mindoro, Philippines
    val defaultLat = 12.7924
    val defaultLng = 121.4316
    val defaultLocation = "Villapagasa, Bansud, Oriental Mindoro, Philippines"

    // Location priority: Use valid hardware GPS from Firebase if present; otherwise fallback to configured deployment location
    val hasValidGps = latitude in -90.0..90.0 && latitude != 0.0 &&
            longitude in -180.0..180.0 && longitude != 0.0
    val validLat = if (hasValidGps) latitude else defaultLat
    val validLng = if (hasValidGps) longitude else defaultLng
    val isFallback = !hasValidGps
    val resolvedLocName = if (hasValidGps && locationName.isNotBlank() && locationName != "Loading...") {
        locationName
    } else {
        defaultLocation
    }

    var isFullscreen by remember { mutableStateOf(false) }
    var selectedLayer by remember { mutableStateOf(MapLayerType.STREET) }
    var inlineWebView by remember { mutableStateOf<WebView?>(null) }
    var fullscreenWebView by remember { mutableStateOf<WebView?>(null) }

    fun escapeJs(value: String): String {
        return value
            .replace("\\", "\\\\")
            .replace("'", "\\'")
            .replace("\"", "\\\"")
            .replace("\n", " ")
            .replace("\r", " ")
    }

    fun buildHtml(
        lat: Double,
        lng: Double,
        loc: String,
        dev: String,
        isConfiguredLocation: Boolean,
        initialLayer: MapLayerType,
        showBuiltinZoom: Boolean
    ): String {
        val safeLoc = escapeJs(loc)
        val safeDev = escapeJs(dev)
        val latStr = String.format(Locale.US, "%.6f", lat)
        val lngStr = String.format(Locale.US, "%.6f", lng)
        val badgeText = if (isConfiguredLocation) "CONFIGURED DEPLOYMENT LOCATION" else "LIVE HARDWARE GPS"

        return """
            <!DOCTYPE html>
            <html lang="en">
            <head>
                <meta charset="utf-8" />
                <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=yes" />
                <title>PRIME Hardware Deployment Map</title>
                <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css" crossorigin="" />
                <link rel="stylesheet" href="https://cdnjs.cloudflare.com/ajax/libs/leaflet/1.9.4/leaflet.css" crossorigin="" />
                <style>
                    * { box-sizing: border-box; }
                    html, body {
                        height: 100%;
                        width: 100%;
                        margin: 0;
                        padding: 0;
                        background: #E8F5E9;
                        overflow: hidden;
                        font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Helvetica, Arial, sans-serif;
                    }
                    #map {
                        position: absolute;
                        top: 0;
                        left: 0;
                        right: 0;
                        bottom: 0;
                        width: 100%;
                        height: 100%;
                        background: #E8F5E9;
                    }
                    .custom-popup .leaflet-popup-content-wrapper {
                        background: #FFFFFF;
                        border-radius: 12px;
                        box-shadow: 0 4px 16px rgba(0,0,0,0.22);
                        padding: 4px;
                    }
                    .custom-popup .leaflet-popup-content {
                        margin: 8px 12px;
                        line-height: 1.4;
                    }
                    .badge {
                        background: #E8F5E9;
                        color: #105522;
                        font-size: 10px;
                        font-weight: 800;
                        padding: 3px 8px;
                        border-radius: 4px;
                        display: inline-block;
                        letter-spacing: 0.5px;
                        margin-bottom: 6px;
                    }
                    .title {
                        color: #105522;
                        font-weight: 700;
                        font-size: 13px;
                    }
                    .desc {
                        color: #252525;
                        font-size: 11.5px;
                        margin-top: 4px;
                    }
                    .coords {
                        color: #707070;
                        font-size: 10px;
                        margin-top: 4px;
                        font-family: monospace;
                    }
                    .pulse-pin {
                        position: relative;
                        width: 36px;
                        height: 36px;
                    }
                    .pulse-pin svg {
                        filter: drop-shadow(0 3px 6px rgba(0,0,0,0.40));
                    }
                </style>
                <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js" crossorigin=""></script>
            </head>
            <body>
                <div id="map" role="region" aria-label="PRIME Hardware Deployment Map"></div>
                <script>
                    var map, marker, currentTileLayer;
                    var nodeLat = $latStr;
                    var nodeLng = $lngStr;
                    var nodeLoc = "$safeLoc";
                    var nodeTitle = "PRIME Hardware Deployment – $safeDev";
                    var badgeLabel = "$badgeText";
                    var activeLayerKey = "${initialLayer.jsKey}";
                    var tileLayers = {};

                    function buildPopupHtml() {
                        return '<div class="badge">' + badgeLabel + '</div>' +
                               '<div class="title">' + nodeTitle + '</div>' +
                               '<div class="desc"><strong>Deployment Address:</strong><br>' + nodeLoc + '</div>' +
                               '<div class="coords">Lat: ' + Number(nodeLat).toFixed(5) + ' | Lng: ' + Number(nodeLng).toFixed(5) + '</div>';
                    }

                    function createTileLayers() {
                        tileLayers = {
                            street: L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
                                maxZoom: 19,
                                subdomains: ['a', 'b', 'c'],
                                attribution: '&copy; OpenStreetMap contributors'
                            }),
                            satellite: L.tileLayer('https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}', {
                                maxZoom: 19,
                                attribution: '&copy; Esri World Imagery'
                            }),
                            terrain: L.tileLayer('https://{s}.tile.opentopomap.org/{z}/{x}/{y}.png', {
                                maxNativeZoom: 17,
                                maxZoom: 19,
                                subdomains: ['a', 'b', 'c'],
                                attribution: '&copy; OpenTopoMap'
                            })
                        };
                    }

                    function initLeafletMap() {
                        if (typeof L === 'undefined') {
                            var fallbackScript = document.createElement('script');
                            fallbackScript.src = 'https://cdnjs.cloudflare.com/ajax/libs/leaflet/1.9.4/leaflet.js';
                            fallbackScript.onload = function() { initLeafletMap(); };
                            document.head.appendChild(fallbackScript);
                            return;
                        }
                        if (map) {
                            map.invalidateSize(true);
                            return;
                        }
                        try {
                            var mapEl = document.getElementById('map');
                            map = L.map('map', {
                                zoomControl: $showBuiltinZoom,
                                attributionControl: false,
                                dragging: true,
                                touchZoom: true,
                                scrollWheelZoom: true,
                                doubleClickZoom: true,
                                boxZoom: true,
                                tap: false
                            }).setView([nodeLat, nodeLng], 15);

                            createTileLayers();
                            currentTileLayer = tileLayers[activeLayerKey] || tileLayers.street;
                            currentTileLayer.addTo(map);

                            var svgIcon = L.divIcon({
                                className: 'pulse-pin',
                                html: '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" width="36" height="36" alt="' + nodeTitle + '"><path fill="#105522" stroke="#FFFFFF" stroke-width="1.2" d="M12 2C8.13 2 5 5.13 5 9c0 5.25 7 13 7 13s7-7.75 7-13c0-3.87-3.13-7-7-7z"/><circle cx="12" cy="9" r="3" fill="#FFC107"/></svg>',
                                iconSize: [36, 36],
                                iconAnchor: [18, 36],
                                popupAnchor: [0, -34]
                            });

                            marker = L.marker([nodeLat, nodeLng], {
                                icon: svgIcon,
                                title: nodeTitle,
                                alt: nodeTitle,
                                riseOnHover: true
                            }).addTo(map);

                            marker.bindPopup(buildPopupHtml(), { className: 'custom-popup' }).openPopup();

                            function forceResize() {
                                if (map) {
                                    map.invalidateSize({ animate: false, pan: false });
                                }
                            }

                            if (typeof ResizeObserver !== 'undefined' && mapEl) {
                                new ResizeObserver(function() {
                                    forceResize();
                                }).observe(mapEl);
                            }

                            setTimeout(forceResize, 80);
                            setTimeout(forceResize, 250);
                            setTimeout(forceResize, 600);
                            setTimeout(forceResize, 1200);
                        } catch (e) {
                            console.error("Leaflet init error:", e);
                        }
                    }

                    window.setMapLayer = function(layerKey) {
                        activeLayerKey = layerKey;
                        if (!map || !tileLayers[layerKey]) return;
                        if (currentTileLayer && map.hasLayer(currentTileLayer)) {
                            map.removeLayer(currentTileLayer);
                        }
                        currentTileLayer = tileLayers[layerKey];
                        currentTileLayer.addTo(map);
                        map.invalidateSize(true);
                    };

                    window.zoomInMap = function() {
                        if (map) map.zoomIn();
                    };

                    window.zoomOutMap = function() {
                        if (map) map.zoomOut();
                    };

                    window.centerOnHardware = function() {
                        if (map && marker) {
                            map.invalidateSize(true);
                            map.setView([nodeLat, nodeLng], 16, { animate: true });
                            marker.openPopup();
                        }
                    };

                    window.updateHardwareLocation = function(lat, lng, locName, devId, isConfigured) {
                        var latChanged = Math.abs(nodeLat - lat) > 0.00001;
                        var lngChanged = Math.abs(nodeLng - lng) > 0.00001;
                        nodeLat = lat;
                        nodeLng = lng;
                        nodeLoc = locName;
                        nodeTitle = "PRIME Hardware Deployment – " + devId;
                        badgeLabel = isConfigured ? "CONFIGURED DEPLOYMENT LOCATION" : "LIVE HARDWARE GPS";
                        if (map && marker) {
                            marker.setLatLng([nodeLat, nodeLng]);
                            marker.setPopupContent(buildPopupHtml());
                            if (latChanged || lngChanged) {
                                map.setView([nodeLat, nodeLng], map.getZoom(), { animate: true });
                            }
                        }
                    };

                    if (document.readyState === 'complete' || document.readyState === 'interactive') {
                        setTimeout(initLeafletMap, 30);
                    } else {
                        window.addEventListener('DOMContentLoaded', initLeafletMap);
                        window.addEventListener('load', initLeafletMap);
                    }
                    window.addEventListener('resize', function() {
                        if (map) map.invalidateSize(true);
                    });
                </script>
            </body>
            </html>
        """.trimIndent()
    }

    // Ensure inline map resizes cleanly when leaving fullscreen
    LaunchedEffect(isFullscreen) {
        if (!isFullscreen) {
            inlineWebView?.postDelayed({
                inlineWebView?.evaluateJavascript("if (window.map) { window.map.invalidateSize(true); }", null)
            }, 180)
        }
    }

    // Fullscreen Dialog View
    if (isFullscreen) {
        Dialog(
            onDismissRequest = { isFullscreen = false },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(PrimeGreenPale)
            ) {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            setBackgroundColor(android.graphics.Color.parseColor("#E8F5E9"))
                            setLayerType(View.LAYER_TYPE_HARDWARE, null)
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.loadWithOverviewMode = true
                            settings.useWideViewPort = true
                            settings.builtInZoomControls = false
                            settings.displayZoomControls = false
                            settings.cacheMode = WebSettings.LOAD_DEFAULT
                            settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                            settings.userAgentString = "PRIME-Palay-Monitoring-App/1.0 (Android)"
                            webChromeClient = WebChromeClient()
                            webViewClient = object : WebViewClient() {
                                override fun onPageFinished(view: WebView?, url: String?) {
                                    super.onPageFinished(view, url)
                                    view?.postDelayed({
                                        view.evaluateJavascript(
                                            "if (window.map) { window.map.invalidateSize(true); window.centerOnHardware(); }",
                                            null
                                        )
                                    }, 200)
                                }
                            }
                            loadDataWithBaseURL(
                                "https://prime-monitoring.local/",
                                buildHtml(
                                    lat = validLat,
                                    lng = validLng,
                                    loc = resolvedLocName,
                                    dev = deviceId,
                                    isConfiguredLocation = isFallback,
                                    initialLayer = selectedLayer,
                                    showBuiltinZoom = false
                                ),
                                "text/html",
                                "UTF-8",
                                null
                            )
                            fullscreenWebView = this
                        }
                    },
                    update = { view ->
                        val latStr = String.format(Locale.US, "%.6f", validLat)
                        val lngStr = String.format(Locale.US, "%.6f", validLng)
                        val safeLoc = escapeJs(resolvedLocName)
                        val safeDev = escapeJs(deviceId)
                        view.postDelayed({
                            view.evaluateJavascript(
                                "if (window.updateHardwareLocation) { window.updateHardwareLocation($latStr, $lngStr, \"$safeLoc\", \"$safeDev\", $isFallback); } if (window.map) { window.map.invalidateSize(true); }",
                                null
                            )
                        }, 180)
                    },
                    modifier = Modifier.fillMaxSize()
                )

                // Top-left Device Location & Address Card (leaves upper-right clear for Close X icon)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PrimeCardWhite.copy(alpha = 0.94f),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .statusBarsPadding()
                        .padding(top = 12.dp, start = 14.dp, end = 64.dp)
                        .widthIn(max = 380.dp)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = if (isFallback) PrimeLowYellow.copy(alpha = 0.20f) else PrimeGreenPale
                            ) {
                                Text(
                                    text = if (isFallback) "Configured Node" else "Live GPS Node",
                                    color = if (isFallback) PrimeGoldDark else PrimeGreenDark,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = deviceId,
                                color = PrimeGreenDark,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = resolvedLocName,
                            color = PrimeTextDark,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = String.format(Locale.US, "%.5f° N, %.5f° E", validLat, validLng),
                            color = PrimeTextLight,
                            fontSize = 10.sp
                        )
                    }
                }

                // Upper-Right Close Button: Simple X icon ONLY (no background, no border, no button container)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(top = 10.dp, end = 12.dp)
                        .size(44.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { isFullscreen = false }
                        )
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close Fullscreen Map",
                        tint = if (selectedLayer == MapLayerType.SATELLITE) PrimeWhite else PrimeGreenDark,
                        modifier = Modifier.size(28.dp)
                    )
                }

                // Bottom Controls Row: Layer Selector (Left) + Zoom & Recenter (Right)
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    // Map Layer Selector (Street, Satellite, Terrain)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = PrimeCardWhite.copy(alpha = 0.96f),
                        shadowElevation = 6.dp
                    ) {
                        Column(modifier = Modifier.padding(6.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Layers,
                                    contentDescription = null,
                                    tint = PrimeGreenDark,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Map Layer",
                                    color = PrimeGreenDark,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                MapLayerType.values().forEach { layer ->
                                    val isSelected = selectedLayer == layer
                                    Surface(
                                        onClick = {
                                            selectedLayer = layer
                                            fullscreenWebView?.evaluateJavascript(
                                                "if (window.setMapLayer) { window.setMapLayer('${layer.jsKey}'); }",
                                                null
                                            )
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isSelected) PrimeGreenDark else PrimeBgScreen
                                    ) {
                                        Text(
                                            text = layer.label,
                                            color = if (isSelected) PrimeWhite else PrimeTextDark,
                                            fontSize = 11.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Zoom In, Zoom Out, and Recenter Controls
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = PrimeCardWhite.copy(alpha = 0.96f),
                            shadowElevation = 6.dp
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                IconButton(
                                    onClick = {
                                        fullscreenWebView?.evaluateJavascript("if (window.zoomInMap) { window.zoomInMap(); }", null)
                                    },
                                    modifier = Modifier.size(42.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = "Zoom In",
                                        tint = PrimeGreenDark
                                    )
                                }
                                HorizontalDivider(
                                    modifier = Modifier.width(28.dp),
                                    color = PrimeDivider
                                )
                                IconButton(
                                    onClick = {
                                        fullscreenWebView?.evaluateJavascript("if (window.zoomOutMap) { window.zoomOutMap(); }", null)
                                    },
                                    modifier = Modifier.size(42.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Remove,
                                        contentDescription = "Zoom Out",
                                        tint = PrimeGreenDark
                                    )
                                }
                            }
                        }

                        // Locate / Recenter on Hardware Node
                        FloatingActionButton(
                            onClick = {
                                fullscreenWebView?.evaluateJavascript("if (window.centerOnHardware) { window.centerOnHardware(); }", null)
                            },
                            containerColor = PrimeGreenDark,
                            contentColor = PrimeWhite,
                            shape = CircleShape,
                            modifier = Modifier.size(46.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MyLocation,
                                contentDescription = "Recenter on Hardware",
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // Standard Inline Card Map
    Card(
        colors = CardDefaults.cardColors(containerColor = PrimeCardWhite),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Map,
                        contentDescription = null,
                        tint = PrimeGreen,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Hardware Deployment Map",
                        color = PrimeGreenDark,
                        fontWeight = FontWeight.Bold,
                        fontFamily = CenturyGothicFontFamily,
                        fontSize = 15.sp
                    )
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (isFallback) PrimeLowYellow.copy(alpha = 0.16f) else PrimeGreenPale
                ) {
                    Text(
                        text = if (isFallback) "Configured Deployment Location" else "Live Hardware GPS",
                        color = if (isFallback) PrimeGoldDark else PrimeGreenDark,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(PrimeGreenPale)
            ) {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            setBackgroundColor(android.graphics.Color.parseColor("#E8F5E9"))
                            setLayerType(View.LAYER_TYPE_HARDWARE, null)
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.loadWithOverviewMode = true
                            settings.useWideViewPort = true
                            settings.cacheMode = WebSettings.LOAD_DEFAULT
                            settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                            settings.userAgentString = "PRIME-Palay-Monitoring-App/1.0 (Android)"
                            webChromeClient = WebChromeClient()
                            webViewClient = object : WebViewClient() {
                                override fun onPageFinished(view: WebView?, url: String?) {
                                    super.onPageFinished(view, url)
                                    view?.postDelayed({
                                        view.evaluateJavascript("if (window.map) { window.map.invalidateSize(true); }", null)
                                    }, 200)
                                }
                            }
                            loadDataWithBaseURL(
                                "https://prime-monitoring.local/",
                                buildHtml(
                                    lat = validLat,
                                    lng = validLng,
                                    loc = resolvedLocName,
                                    dev = deviceId,
                                    isConfiguredLocation = isFallback,
                                    initialLayer = selectedLayer,
                                    showBuiltinZoom = true
                                ),
                                "text/html",
                                "UTF-8",
                                null
                            )
                            inlineWebView = this
                        }
                    },
                    update = { view ->
                        val latStr = String.format(Locale.US, "%.6f", validLat)
                        val lngStr = String.format(Locale.US, "%.6f", validLng)
                        val safeLoc = escapeJs(resolvedLocName)
                        val safeDev = escapeJs(deviceId)
                        view.postDelayed({
                            view.evaluateJavascript(
                                "if (window.updateHardwareLocation) { window.updateHardwareLocation($latStr, $lngStr, \"$safeLoc\", \"$safeDev\", $isFallback); } if (window.setMapLayer) { window.setMapLayer('${selectedLayer.jsKey}'); } if (window.map) { window.map.invalidateSize(true); }",
                                null
                            )
                        }, 250)
                    },
                    modifier = Modifier.fillMaxSize()
                )

                // Floating Map Controls: Recenter and Maximize
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Recenter on Hardware Button
                    Surface(
                        modifier = Modifier.size(38.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = PrimeCardWhite.copy(alpha = 0.95f),
                        shadowElevation = 4.dp
                    ) {
                        IconButton(
                            onClick = {
                                inlineWebView?.evaluateJavascript("if (window.centerOnHardware) { window.centerOnHardware(); }", null)
                            },
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MyLocation,
                                contentDescription = "Center on Hardware",
                                tint = PrimeGreenDark,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // Maximize to Fullscreen Button
                    Surface(
                        modifier = Modifier.size(38.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = PrimeCardWhite.copy(alpha = 0.95f),
                        shadowElevation = 4.dp
                    ) {
                        IconButton(
                            onClick = { isFullscreen = true },
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Fullscreen,
                                contentDescription = "Expand to Fullscreen",
                                tint = PrimeGreenDark,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            val latFormatted = String.format(Locale.US, "%.4f", validLat)
            val lngFormatted = String.format(Locale.US, "%.4f", validLng)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Node: $deviceId • ${if (isFallback) "Configured" else "GPS"}: $latFormatted, $lngFormatted",
                    color = PrimeTextLight,
                    fontSize = 11.sp
                )
            }
        }
    }
}
