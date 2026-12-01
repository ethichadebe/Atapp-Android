import { afterEach, describe, expect, it, vi } from "vitest";

// In the Android app, a tapped widget slide (or the notification) is held by
// Android until the page takes it: on start, when Android signals, and when
// the app comes back to the front.

const waiting: { objectId?: number } = {};
const resumeListeners: (() => void)[] = [];

vi.mock("@capacitor/core", () => ({
  Capacitor: { isNativePlatform: () => true, convertFileSrc: (p: string) => p },
  registerPlugin: () => ({
    takeOpenArt: async () => {
      const taken = { ...waiting };
      delete waiting.objectId;
      return taken;
    },
  }),
}));
vi.mock("@capacitor/app", () => ({
  App: {
    addListener: async (_e: string, fn: () => void) => {
      resumeListeners.push(fn);
      return { remove: async () => void resumeListeners.splice(resumeListeners.indexOf(fn), 1) };
    },
  },
}));
vi.mock("@capacitor/preferences", () => ({ Preferences: {} }));
vi.mock("@capacitor/splash-screen", () => ({ SplashScreen: {} }));
vi.mock("@capacitor/status-bar", () => ({ StatusBar: {}, Style: {} }));

// The page's window, for the "atappopenart" signal (tests run in Node).
vi.stubGlobal("window", new EventTarget());

const { onOpenArt } = await import("./native");
const settle = () => new Promise((r) => setTimeout(r, 0));

afterEach(() => {
  delete waiting.objectId;
});

describe("onOpenArt", () => {
  it("opens the artwork a tap left waiting when the app started", async () => {
    waiting.objectId = 26000;
    const open = vi.fn();
    const stop = onOpenArt(open);
    await settle();
    expect(open).toHaveBeenCalledWith(26000);
    stop();
  });

  it("opens a later tap when Android signals, or when the app comes back, and each only once", async () => {
    const open = vi.fn();
    const stop = onOpenArt(open);
    await settle();
    expect(open).not.toHaveBeenCalled();

    waiting.objectId = 7;
    window.dispatchEvent(new Event("atappopenart"));
    await settle();
    expect(open).toHaveBeenLastCalledWith(7);

    waiting.objectId = 8;
    resumeListeners.forEach((fn) => fn());
    await settle();
    expect(open).toHaveBeenLastCalledWith(8);

    resumeListeners.forEach((fn) => fn());
    window.dispatchEvent(new Event("atappopenart"));
    await settle();
    expect(open).toHaveBeenCalledTimes(2);
    stop();
  });

  it("stops listening when the gallery goes", async () => {
    const open = vi.fn();
    onOpenArt(open)();
    await settle();
    waiting.objectId = 9;
    window.dispatchEvent(new Event("atappopenart"));
    await settle();
    expect(open).not.toHaveBeenCalled();
  });
});
