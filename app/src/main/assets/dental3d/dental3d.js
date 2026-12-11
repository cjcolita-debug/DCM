(function () {
    "use strict";

    var container = document.getElementById("canvas-container");
    var labelsLayer = document.getElementById("labels-layer");
    var fallbackEl = document.getElementById("fallback");

    function reportError(message) {
        if (fallbackEl) {
            fallbackEl.style.display = "flex";
            fallbackEl.textContent = message;
        }
        if (window.AndroidBridge && typeof window.AndroidBridge.onWebGlError === "function") {
            window.AndroidBridge.onWebGlError(message);
        }
    }

    if (typeof THREE === "undefined") {
        reportError("Offline Three.js library failed to load.");
        return;
    }

    // Verify WebGL support before creating renderer
    var testCanvas = document.createElement("canvas");
    var glCtx = null;
    try {
        glCtx = testCanvas.getContext("webgl2") || testCanvas.getContext("webgl") || testCanvas.getContext("experimental-webgl");
    } catch (e) {
        glCtx = null;
    }
    if (!glCtx) {
        reportError("WebGL is not supported or is disabled on this device.");
        return;
    }

    // Scene & Renderer
    var isDarkMode = false;
    var FOV_DEG = 38;
    var scene = new THREE.Scene();
    scene.background = new THREE.Color(0xEAEFF5);

    function currentAspect() {
        return Math.max(window.innerWidth, 1) / Math.max(window.innerHeight, 1);
    }

    var camera = new THREE.PerspectiveCamera(FOV_DEG, currentAspect(), 0.1, 120);

    var renderer;
    try {
        renderer = new THREE.WebGLRenderer({ antialias: true, alpha: false, powerPreference: "high-performance" });
    } catch (err) {
        reportError("Unable to create 3D WebGL renderer.");
        return;
    }
    renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 2));
    renderer.setSize(window.innerWidth, window.innerHeight);
    renderer.outputEncoding = THREE.sRGBEncoding;
    renderer.toneMapping = THREE.ACESFilmicToneMapping;
    renderer.toneMappingExposure = 0.94;
    container.appendChild(renderer.domElement);

    renderer.domElement.addEventListener("webglcontextlost", function (e) {
        e.preventDefault();
        reportError("WebGL graphics context was lost. Please reopen the 3D view.");
    });

    // Balanced Studio Lighting (prevents overexposure and preserves enamel & gingival contours)
    var hemiLight = new THREE.HemisphereLight(0xFFFFFF, 0x7A8B9E, 0.56);
    hemiLight.position.set(0, 12, 0);
    scene.add(hemiLight);

    var keyLight = new THREE.DirectionalLight(0xFFFDF8, 0.78);
    keyLight.position.set(5, 8, 10);
    scene.add(keyLight);

    var fillLight = new THREE.DirectionalLight(0xCFE4F8, 0.30);
    fillLight.position.set(-7, 2, 6);
    scene.add(fillLight);

    var rimLight = new THREE.DirectionalLight(0xD8E4F2, 0.28);
    rimLight.position.set(0, -6, -9);
    scene.add(rimLight);

    // Clean Studio Grid Floor
    var gridHelper = new THREE.GridHelper(28, 34, 0xC4D1E0, 0xD8E2EE);
    gridHelper.position.y = -2.35;
    scene.add(gridHelper);

    // Root Dental Model Group
    var archRoot = new THREE.Group();
    scene.add(archRoot);

    var toothObjects = {}; // fdiNumber -> { group, mesh, labelEl, fdi, isUpper, labelAnchor, data }
    var clickableMeshes = [];
    var selectedFdi = null;
    var currentChartState = { dentitionMode: "PERMANENT", teeth: [] };
    var currentPreset = "FRONT";

    // Aspect-aware camera distance so full upper & lower arches fit cleanly on portrait AND landscape screens
    function computeRadiusForHalfWidth(halfWidth, minLandscapeRadius) {
        var aspect = currentAspect();
        var tanHalfFov = Math.tan((FOV_DEG * Math.PI) / 360.0);
        var horizTan = tanHalfFov * aspect;
        var radiusForWidth = halfWidth / Math.max(horizTan, 0.12);
        return Math.max(minLandscapeRadius, radiusForWidth);
    }

    function getCameraBounds() {
        var frontR = computeRadiusForHalfWidth(3.55, 10.5);
        return {
            minRadius: Math.max(5.5, frontR * 0.36),
            maxRadius: Math.max(24.0, frontR * 1.65),
            frontRadius: frontR,
            archRadius: computeRadiusForHalfWidth(3.45, 9.6),
        };
    }

    var MIN_PHI = 0.14;
    var MAX_PHI = Math.PI - 0.14;
    var initialBounds = getCameraBounds();

    // Camera spherical orbit + smooth lerp state
    var interactionMode = "TURN"; // "TURN" | "MOVE"
    var currentSpherical = { theta: 0, phi: Math.PI * 0.47, radius: initialBounds.frontRadius };
    var targetSpherical = { theta: 0, phi: Math.PI * 0.47, radius: initialBounds.frontRadius };
    // Slightly negative lookAt.y keeps the jaws framed above the bottom control pad on portrait phones
    var currentLookAt = new THREE.Vector3(0, -0.35, -0.30);
    var targetLookAt = new THREE.Vector3(0, -0.35, -0.30);
    var upperArchGroup = null;
    var lowerArchGroup = null;

    function updateCameraImmediate() {
        var sinPhi = Math.sin(currentSpherical.phi);
        camera.position.set(
            currentLookAt.x + currentSpherical.radius * sinPhi * Math.sin(currentSpherical.theta),
            currentLookAt.y + currentSpherical.radius * Math.cos(currentSpherical.phi),
            currentLookAt.z + currentSpherical.radius * sinPhi * Math.cos(currentSpherical.theta)
        );
        camera.lookAt(currentLookAt);
    }

    function applyThemeColors() {
        document.body.classList.toggle("dark", isDarkMode);
        scene.background = new THREE.Color(isDarkMode ? 0x101318 : 0xEAEFF5);
        scene.remove(gridHelper);
        gridHelper = new THREE.GridHelper(
            28,
            34,
            isDarkMode ? 0x2A3240 : 0xC4D1E0,
            isDarkMode ? 0x1B2029 : 0xD8E2EE
        );
        gridHelper.position.y = -2.35;
        scene.add(gridHelper);
    }

    // Parabolic dental arch curve point (t in [-1, +1]; negative = Patient's Right = viewer left)
    function archPosition(t, widthScale, depthScale) {
        var angle = t * Math.PI * 0.56;
        var x = Math.sin(angle) * widthScale;
        var z = (Math.cos(angle) - 0.35) * depthScale;
        return new THREE.Vector3(x, 0, z);
    }

    function createGingivaMesh(isUpper, isPrimary) {
        var widthScale = (isUpper ? 2.48 : 2.28) * (isPrimary ? 0.80 : 1.0);
        var depthScale = (isUpper ? 2.38 : 2.18) * (isPrimary ? 0.78 : 1.0);
        var pts = [];
        for (var i = 0; i <= 32; i++) {
            var t = -1.03 + (2.06 * i) / 32;
            var p = archPosition(t, widthScale, depthScale);
            p.y = isUpper ? 0.62 : -0.62;
            pts.push(p);
        }
        var curve = new THREE.CatmullRomCurve3(pts);
        var tubeGeo = new THREE.TubeGeometry(curve, 48, isPrimary ? 0.32 : 0.38, 16, false);
        tubeGeo.scale(1.0, 1.16, 1.0);

        var gumMat = new THREE.MeshStandardMaterial({
            color: 0xD4767F,
            roughness: 0.44,
            metalness: 0.04,
        });

        var gumGroup = new THREE.Group();
        var tubeMesh = new THREE.Mesh(tubeGeo, gumMat);
        gumGroup.add(tubeMesh);

        // Rounded posterior caps
        var capGeo = new THREE.SphereGeometry(isPrimary ? 0.32 : 0.38, 14, 12);
        capGeo.scale(1.0, 1.16, 1.0);
        var capL = new THREE.Mesh(capGeo, gumMat);
        capL.position.copy(pts[0]);
        var capR = new THREE.Mesh(capGeo, gumMat);
        capR.position.copy(pts[pts.length - 1]);
        gumGroup.add(capL);
        gumGroup.add(capR);

        return gumGroup;
    }

    function createToothCrownGeometry(toothIndex, isPrimary, style) {
        var scaleFactor = isPrimary ? 0.82 : 1.0;

        if (style === "IMPLANT") {
            return new THREE.CylinderGeometry(0.11 * scaleFactor, 0.09 * scaleFactor, 0.56 * scaleFactor, 12);
        }
        if (style === "ROOT_FRAGMENT") {
            return new THREE.CylinderGeometry(0.14 * scaleFactor, 0.16 * scaleFactor, 0.24 * scaleFactor, 10);
        }

        // Anatomically differentiated tooth crown shapes with snug interdental contact
        var width, height, depth;
        if (toothIndex === 1) {
            width = 0.40; height = 0.54; depth = 0.24;
        } else if (toothIndex === 2) {
            width = 0.34; height = 0.50; depth = 0.23;
        } else if (toothIndex === 3) {
            width = 0.36; height = 0.56; depth = 0.28;
        } else if (toothIndex === 4 || toothIndex === 5) {
            width = 0.37; height = 0.49; depth = 0.34;
        } else {
            width = 0.47; height = 0.47; depth = 0.42;
        }

        width *= scaleFactor;
        height *= scaleFactor;
        depth *= scaleFactor;

        var geo = new THREE.SphereGeometry(0.5, 18, 14);
        var posAttr = geo.attributes.position;
        for (var i = 0; i < posAttr.count; i++) {
            var vx = posAttr.getX(i);
            var vy = posAttr.getY(i);
            var vz = posAttr.getZ(i);

            var sqX = Math.sign(vx) * Math.pow(Math.abs(vx), 0.70) * width;
            var sqZ = Math.sign(vz) * Math.pow(Math.abs(vz), 0.74) * depth;
            var sqY = Math.sign(vy) * Math.pow(Math.abs(vy), 0.78) * height;

            if (toothIndex === 3 && vy < -0.15) {
                sqX *= 0.80;
            } else if (toothIndex >= 6 && Math.abs(vy) > 0.24) {
                var cusp = 0.036 * Math.cos(vx * 6.0) * Math.cos(vz * 6.0);
                sqY += Math.sign(vy) * cusp;
            }

            posAttr.setXYZ(i, sqX, sqY, sqZ);
        }
        geo.computeVertexNormals();
        return geo;
    }

    function buildToothMaterial(toothData, isSelected) {
        var colorHex = toothData.colorHex || "#F2EEE5";
        var visualStyle = toothData.visualStyle || "NORMAL";
        var isMissing = visualStyle === "MISSING";
        var isTranslucent = visualStyle === "IMPACTED";
        var isMetal = visualStyle === "IMPLANT" || visualStyle === "AMALGAM";

        return new THREE.MeshStandardMaterial({
            color: new THREE.Color(colorHex),
            roughness: isMetal ? 0.30 : 0.28,
            metalness: isMetal ? 0.55 : 0.04,
            transparent: isMissing || isTranslucent,
            opacity: isMissing ? 0.16 : (isTranslucent ? 0.54 : 1.0),
            wireframe: false,
            emissive: isSelected ? new THREE.Color(0x1565C0) : new THREE.Color(0x000000),
            emissiveIntensity: isSelected ? 0.42 : 0.0,
        });
    }

    function clearArch() {
        while (archRoot.children.length > 0) {
            var child = archRoot.children[0];
            archRoot.remove(child);
        }
        labelsLayer.innerHTML = "";
        toothObjects = {};
        clickableMeshes = [];
        upperArchGroup = null;
        lowerArchGroup = null;
    }

    function getQuadrantSlots(dentitionMode) {
        if (dentitionMode === "PRIMARY") {
            return {
                upperRight: [55, 54, 53, 52, 51],
                upperLeft: [61, 62, 63, 64, 65],
                lowerRight: [85, 84, 83, 82, 81],
                lowerLeft: [71, 72, 73, 74, 75],
                isPrimary: true,
            };
        }
        return {
            upperRight: [18, 17, 16, 15, 14, 13, 12, 11],
            upperLeft: [21, 22, 23, 24, 25, 26, 27, 28],
            lowerRight: [48, 47, 46, 45, 44, 43, 42, 41],
            lowerLeft: [31, 32, 33, 34, 35, 36, 37, 38],
            isPrimary: false,
        };
    }

    function buildDentalArch(state) {
        clearArch();

        var dataByFdi = {};
        (state.teeth || []).forEach(function (t) {
            dataByFdi[t.fdiNumber] = t;
        });

        var slots = getQuadrantSlots(state.dentitionMode || "PERMANENT");
        var isPrimary = slots.isPrimary;

        upperArchGroup = new THREE.Group();
        lowerArchGroup = new THREE.Group();
        archRoot.add(upperArchGroup);
        archRoot.add(lowerArchGroup);

        upperArchGroup.add(createGingivaMesh(true, isPrimary));
        lowerArchGroup.add(createGingivaMesh(false, isPrimary));

        function populateArch(targetGroup, rightList, leftList, isUpper) {
            var fullOrder = rightList.concat(leftList);
            var count = fullOrder.length;
            var widthScale = (isUpper ? 2.45 : 2.25) * (isPrimary ? 0.80 : 1.0);
            var depthScale = (isUpper ? 2.35 : 2.15) * (isPrimary ? 0.78 : 1.0);

            for (var i = 0; i < count; i++) {
                var fdi = fullOrder[i];
                var toothIndex = fdi % 10;
                var toothData = dataByFdi[fdi] || {
                    fdiNumber: fdi,
                    colorHex: "#F2EEE5",
                    badge: "",
                    visualStyle: "NORMAL",
                };

                var t = -0.94 + (1.88 * i) / (count - 1);
                var pos = archPosition(t, widthScale, depthScale);
                var nextPos = archPosition(t + 0.02, widthScale, depthScale);
                var tangent = new THREE.Vector3().subVectors(nextPos, pos).normalize();
                var yaw = Math.atan2(tangent.x, tangent.z) - Math.PI / 2;

                var isImpacted = toothData.visualStyle === "IMPACTED";
                var baseY = isUpper
                    ? (isImpacted ? 0.56 : 0.29)
                    : (isImpacted ? -0.56 : -0.29);

                var group = new THREE.Group();
                group.position.set(pos.x, baseY, pos.z);
                group.rotation.y = yaw;
                group.rotation.x = isUpper ? 0.08 : -0.08;

                var geo = createToothCrownGeometry(toothIndex, isPrimary, toothData.visualStyle);
                var mat = buildToothMaterial(toothData, selectedFdi === fdi);
                var mesh = new THREE.Mesh(geo, mat);
                mesh.userData = { fdi: fdi };
                group.add(mesh);

                targetGroup.add(group);
                clickableMeshes.push(mesh);

                // Create projected HTML FDI label + clinical badge
                var labelEl = document.createElement("div");
                labelEl.className = "tooth-label" + (selectedFdi === fdi ? " selected" : "");
                labelEl.setAttribute("data-fdi", String(fdi));

                var numSpan = document.createElement("span");
                numSpan.className = "fdi-num";
                numSpan.textContent = String(fdi);
                labelEl.appendChild(numSpan);

                if (toothData.badge) {
                    var badgeSpan = document.createElement("span");
                    badgeSpan.className = "finding-badge";
                    badgeSpan.textContent = toothData.badge;
                    labelEl.appendChild(badgeSpan);
                }

                (function (fdiNum) {
                    labelEl.addEventListener("click", function (ev) {
                        ev.stopPropagation();
                        handleToothPicked(fdiNum);
                    });
                })(fdi);

                labelsLayer.appendChild(labelEl);

                // Compact outward radial anchor so labels frame the full arch cleanly
                var radialOut = new THREE.Vector3(pos.x, 0, pos.z).normalize().multiplyScalar(0.46);
                var labelOffset = new THREE.Vector3(
                    pos.x + radialOut.x,
                    isUpper ? 0.78 : -0.82,
                    pos.z + radialOut.z
                );

                toothObjects[fdi] = {
                    group: group,
                    mesh: mesh,
                    labelEl: labelEl,
                    fdi: fdi,
                    isUpper: isUpper,
                    labelAnchor: labelOffset,
                    data: toothData,
                };
            }
        }

        populateArch(upperArchGroup, slots.upperRight, slots.upperLeft, true);
        populateArch(lowerArchGroup, slots.lowerRight, slots.lowerLeft, false);
    }

    function handleToothPicked(fdiNumber) {
        selectedFdi = fdiNumber;
        Object.keys(toothObjects).forEach(function (key) {
            var item = toothObjects[key];
            var isSel = item.fdi === selectedFdi;
            item.labelEl.classList.toggle("selected", isSel);
            if (item.mesh && item.mesh.material) {
                item.mesh.material.emissive.setHex(isSel ? 0x1565C0 : 0x000000);
                item.mesh.material.emissiveIntensity = isSel ? 0.42 : 0.0;
            }
        });
        if (window.AndroidBridge && typeof window.AndroidBridge.onToothSelected === "function") {
            window.AndroidBridge.onToothSelected(fdiNumber);
        }
    }

    // Raycaster for direct 3D tooth tapping
    var raycaster = new THREE.Raycaster();
    var pointerNdc = new THREE.Vector2();

    function pickToothAtClientCoords(clientX, clientY) {
        var rect = renderer.domElement.getBoundingClientRect();
        pointerNdc.x = ((clientX - rect.left) / rect.width) * 2 - 1;
        pointerNdc.y = -((clientY - rect.top) / rect.height) * 2 + 1;
        raycaster.setFromCamera(pointerNdc, camera);
        var hits = raycaster.intersectObjects(clickableMeshes, false);
        if (hits.length > 0 && hits[0].object && hits[0].object.userData && hits[0].object.userData.fdi) {
            handleToothPicked(hits[0].object.userData.fdi);
        }
    }

    // Touch & Pointer Gesture Controls (1-finger orbit/pan, 2-finger pinch-zoom + pan, tap pick)
    var activePointers = {};
    var pointerDownTime = 0;
    var pointerDownPos = { x: 0, y: 0 };
    var pointerMoved = false;
    var prevPinchDist = null;
    var prevMidpoint = null;

    function getPointerList() {
        return Object.keys(activePointers).map(function (id) { return activePointers[id]; });
    }

    function panByScreenDelta(dx, dy) {
        var panSpeed = currentSpherical.radius * 0.0014;
        var right = new THREE.Vector3();
        var up = new THREE.Vector3();
        camera.updateMatrixWorld();
        right.setFromMatrixColumn(camera.matrixWorld, 0);
        up.setFromMatrixColumn(camera.matrixWorld, 1);

        targetLookAt.addScaledVector(right, -dx * panSpeed);
        targetLookAt.addScaledVector(up, dy * panSpeed);
        targetLookAt.x = Math.max(-4.0, Math.min(4.0, targetLookAt.x));
        targetLookAt.y = Math.max(-3.5, Math.min(3.5, targetLookAt.y));
        targetLookAt.z = Math.max(-4.0, Math.min(4.0, targetLookAt.z));
    }

    renderer.domElement.addEventListener("pointerdown", function (e) {
        activePointers[e.pointerId] = { x: e.clientX, y: e.clientY };
        var list = getPointerList();
        if (list.length === 1) {
            pointerDownTime = Date.now();
            pointerDownPos = { x: e.clientX, y: e.clientY };
            pointerMoved = false;
            prevPinchDist = null;
            prevMidpoint = null;
        } else if (list.length === 2) {
            pointerMoved = true;
            prevPinchDist = Math.hypot(list[0].x - list[1].x, list[0].y - list[1].y);
            prevMidpoint = { x: (list[0].x + list[1].x) / 2, y: (list[0].y + list[1].y) / 2 };
        }
    });

    renderer.domElement.addEventListener("pointermove", function (e) {
        if (!activePointers[e.pointerId]) return;
        var prev = activePointers[e.pointerId];
        var dx = e.clientX - prev.x;
        var dy = e.clientY - prev.y;
        activePointers[e.pointerId] = { x: e.clientX, y: e.clientY };

        var bounds = getCameraBounds();
        var list = getPointerList();
        if (list.length === 1) {
            if (Math.hypot(e.clientX - pointerDownPos.x, e.clientY - pointerDownPos.y) > 8) {
                pointerMoved = true;
            }
            if (interactionMode === "TURN") {
                targetSpherical.theta -= dx * 0.0085;
                targetSpherical.phi = Math.max(MIN_PHI, Math.min(MAX_PHI, targetSpherical.phi - dy * 0.0085));
            } else {
                panByScreenDelta(dx, dy);
            }
        } else if (list.length === 2) {
            var dist = Math.hypot(list[0].x - list[1].x, list[0].y - list[1].y);
            var mid = { x: (list[0].x + list[1].x) / 2, y: (list[0].y + list[1].y) / 2 };
            if (prevPinchDist != null && dist > 0) {
                var zoomFactor = prevPinchDist / dist;
                targetSpherical.radius = Math.max(bounds.minRadius, Math.min(bounds.maxRadius, targetSpherical.radius * zoomFactor));
            }
            if (prevMidpoint != null) {
                panByScreenDelta(mid.x - prevMidpoint.x, mid.y - prevMidpoint.y);
            }
            prevPinchDist = dist;
            prevMidpoint = mid;
        }
    });

    function onPointerEnd(e) {
        var wasSingleTap = Object.keys(activePointers).length === 1 && !pointerMoved && (Date.now() - pointerDownTime < 280);
        delete activePointers[e.pointerId];
        if (Object.keys(activePointers).length < 2) {
            prevPinchDist = null;
            prevMidpoint = null;
        }
        if (wasSingleTap) {
            pickToothAtClientCoords(e.clientX, e.clientY);
        }
    }

    renderer.domElement.addEventListener("pointerup", onPointerEnd);
    renderer.domElement.addEventListener("pointercancel", onPointerEnd);

    renderer.domElement.addEventListener("wheel", function (e) {
        e.preventDefault();
        var bounds = getCameraBounds();
        targetSpherical.radius = Math.max(bounds.minRadius, Math.min(bounds.maxRadius, targetSpherical.radius + e.deltaY * 0.012));
    }, { passive: false });

    // Project 3D tooth anchors to crisp 2D HTML labels
    var projVec = new THREE.Vector3();
    function updateProjectedLabels() {
        var width = window.innerWidth;
        var height = window.innerHeight;
        Object.keys(toothObjects).forEach(function (key) {
            var item = toothObjects[key];
            var archVisible = item.isUpper
                ? (!upperArchGroup || upperArchGroup.visible)
                : (!lowerArchGroup || lowerArchGroup.visible);
            if (!archVisible) {
                item.labelEl.style.display = "none";
                return;
            }
            projVec.copy(item.labelAnchor);
            projVec.project(camera);

            if (projVec.z > 1.0) {
                item.labelEl.style.display = "none";
                return;
            }
            var sx = (projVec.x * 0.5 + 0.5) * width;
            var sy = (-projVec.y * 0.5 + 0.5) * height;
            item.labelEl.style.display = "flex";
            item.labelEl.style.left = sx.toFixed(1) + "px";
            item.labelEl.style.top = sy.toFixed(1) + "px";
            item.labelEl.style.opacity = (item.fdi === selectedFdi || item.data.badge) ? "1" : "0.88";
        });
    }

    // Animation Loop
    function animate() {
        requestAnimationFrame(animate);
        var lerp = 0.14;
        currentSpherical.theta += (targetSpherical.theta - currentSpherical.theta) * lerp;
        currentSpherical.phi += (targetSpherical.phi - currentSpherical.phi) * lerp;
        currentSpherical.radius += (targetSpherical.radius - currentSpherical.radius) * lerp;
        currentLookAt.lerp(targetLookAt, lerp);

        updateCameraImmediate();
        renderer.render(scene, camera);
        updateProjectedLabels();
    }

    function applyCameraPreset(preset, immediate) {
        currentPreset = preset || "FRONT";
        var bounds = getCameraBounds();
        if (upperArchGroup) upperArchGroup.visible = true;
        if (lowerArchGroup) lowerArchGroup.visible = true;

        if (currentPreset === "UPPER") {
            if (lowerArchGroup) lowerArchGroup.visible = false;
            targetSpherical.theta = 0;
            targetSpherical.phi = Math.PI * 0.78;
            targetSpherical.radius = bounds.archRadius;
            targetLookAt.set(0, 0.25, -0.35);
        } else if (currentPreset === "LOWER") {
            if (upperArchGroup) upperArchGroup.visible = false;
            targetSpherical.theta = 0;
            targetSpherical.phi = Math.PI * 0.22;
            targetSpherical.radius = bounds.archRadius;
            targetLookAt.set(0, -0.30, -0.35);
        } else {
            targetSpherical.theta = 0;
            targetSpherical.phi = Math.PI * 0.47;
            targetSpherical.radius = bounds.frontRadius;
            targetLookAt.set(0, -0.35, -0.30);
        }

        if (immediate) {
            currentSpherical.theta = targetSpherical.theta;
            currentSpherical.phi = targetSpherical.phi;
            currentSpherical.radius = targetSpherical.radius;
            currentLookAt.copy(targetLookAt);
            updateCameraImmediate();
        }
    }

    window.addEventListener("resize", function () {
        camera.aspect = currentAspect();
        camera.updateProjectionMatrix();
        renderer.setSize(window.innerWidth, window.innerHeight);
        applyCameraPreset(currentPreset, false);
    });

    // Public Bridge API invoked from Android Compose
    window.updateDentalChart = function (jsonString) {
        try {
            var parsed = typeof jsonString === "string" ? JSON.parse(jsonString) : jsonString;
            currentChartState = parsed || { dentitionMode: "PERMANENT", teeth: [] };
            buildDentalArch(currentChartState);
            applyCameraPreset(currentPreset, true);
        } catch (err) {
            reportError("Failed to synchronize 3D dental chart data.");
        }
    };

    window.setCameraPreset = function (preset) {
        applyCameraPreset(preset, false);
    };

    window.resetCamera = function () {
        applyCameraPreset("FRONT", false);
    };

    window.setInteractionMode = function (mode) {
        interactionMode = mode === "MOVE" ? "MOVE" : "TURN";
    };

    window.nudgeCamera = function (direction) {
        if (interactionMode === "TURN") {
            var step = 0.28;
            if (direction === "LEFT") targetSpherical.theta -= step;
            else if (direction === "RIGHT") targetSpherical.theta += step;
            else if (direction === "UP") targetSpherical.phi = Math.max(MIN_PHI, targetSpherical.phi - step);
            else if (direction === "DOWN") targetSpherical.phi = Math.min(MAX_PHI, targetSpherical.phi + step);
        } else {
            var panPx = 38;
            if (direction === "LEFT") panByScreenDelta(-panPx, 0);
            else if (direction === "RIGHT") panByScreenDelta(panPx, 0);
            else if (direction === "UP") panByScreenDelta(0, -panPx);
            else if (direction === "DOWN") panByScreenDelta(0, panPx);
        }
    };

    window.zoomCamera = function (direction) {
        var bounds = getCameraBounds();
        var step = Math.max(1.4, bounds.frontRadius * 0.14);
        var delta = direction > 0 ? -step : step;
        targetSpherical.radius = Math.max(bounds.minRadius, Math.min(bounds.maxRadius, targetSpherical.radius + delta));
    };

    window.selectTooth = function (fdiNumber) {
        selectedFdi = fdiNumber;
        Object.keys(toothObjects).forEach(function (key) {
            var item = toothObjects[key];
            var isSel = item.fdi === selectedFdi;
            item.labelEl.classList.toggle("selected", isSel);
            if (item.mesh && item.mesh.material) {
                item.mesh.material.emissive.setHex(isSel ? 0x1565C0 : 0x000000);
                item.mesh.material.emissiveIntensity = isSel ? 0.42 : 0.0;
            }
        });
    };

    window.setTheme = function (dark) {
        isDarkMode = !!dark;
        applyThemeColors();
    };

    // Initial render
    buildDentalArch(currentChartState);
    applyCameraPreset("FRONT", true);
    animate();

    if (window.AndroidBridge && typeof window.AndroidBridge.onViewerReady === "function") {
        window.AndroidBridge.onViewerReady();
    }
})();
