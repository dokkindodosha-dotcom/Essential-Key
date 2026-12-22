package com.example.freezer;

interface IFreezerShellService {
    void destroy() = 16777114;
    int setPackageEnabled(String packageName, boolean enabled) = 1;
    int getPackageState(String packageName) = 2;
}
