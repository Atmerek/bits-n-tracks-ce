void flw_materialFragment() {
    if (flw_fragColor.a < 0.1) {
        discard;
    }
}
