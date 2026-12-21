#ifndef PAWNET_SRC_BROWSER_WINDOW_H_
#define PAWNET_SRC_BROWSER_WINDOW_H_

#include <cstddef>
#include <functional>
#include <memory>
#include <string>
#include <vector>

#include "include/cef_download_item.h"
#include "include/cef_request_context.h"
#include "include/views/cef_browser_view.h"
#include "include/views/cef_label_button.h"
#include "include/views/cef_panel.h"
#include "include/views/cef_textfield.h"
#include "include/views/cef_window.h"
#include "include/views/cef_window_delegate.h"
#include "src/settings.h"

// The main window: a toolbar with the address bar, a tab strip and the page
// area. Each tab is its own CefBrowserView, and only the active one is visible.
class BrowserWindow : public CefWindowDelegate {
 public:
  // Opens a window whose first tab loads the home page from |settings|. The
  // window object lives until its browsers have closed.
  static BrowserWindow* Create(const Settings& settings);

  // Applies saved settings to the open window: colours, search address and
  // shortcuts, and reloads the home pages that are open.
  void ApplySettings(const Settings& settings);

  // Adds a tab that loads |url| and makes it the active tab. A private tab
  // keeps cookies and storage in memory only, and is not recorded in history.
  void OpenTab(const std::string& url, bool is_private = false);
  // A page asked for a new window; it opens as a tab, private when its opener
  // is private.
  void OpenPopupTab(int opener_tab_id, const std::string& url);

  // Handles a browser shortcut (Ctrl+T, Ctrl+F, Alt+Left...). Returns true when
  // |event| was one, so that the page does not receive it.
  bool HandleShortcut(const CefKeyEvent& event);
  void OnFindResult(int tab_id, int active_match, int match_count);

  // Called by PawNetClient on the UI thread.
  void OnTitleChanged(int tab_id, const std::string& title);
  void OnAddressChanged(int tab_id, const std::string& url);
  void OnBrowserClosed();
  void OnFullscreenModeChanged(bool fullscreen);
  // Shows the latest download in the toolbar: name and progress or result.
  void OnDownloadUpdated(CefRefPtr<CefDownloadItem> download_item);
  // A page finished loading in a tab; it is added to the history when the
  // history setting is on.
  void OnPageLoaded(int tab_id, const std::string& url);

  // CefWindowDelegate:
  void OnWindowCreated(CefRefPtr<CefWindow> window) override;
  void OnWindowDestroyed(CefRefPtr<CefWindow> window) override;
  bool CanClose(CefRefPtr<CefWindow> window) override;
  void OnThemeColorsChanged(CefRefPtr<CefWindow> window,
                            bool chrome_theme) override;
  // Alloy style is required: Chrome style allows only one BrowserView per
  // window, and every tab is one.
  cef_runtime_style_t GetWindowRuntimeStyle() override {
    return CEF_RUNTIME_STYLE_ALLOY;
  }

 private:
  struct Tab {
    int id;
    std::string url;
    std::string title;
    CefRefPtr<CefBrowserView> view;
    CefRefPtr<CefLabelButton> button;
    bool is_private = false;
  };

  explicit BrowserWindow(const Settings& settings);

  void BuildUi();
  void ActivateTab(size_t index);
  void CloseActiveTab();
  // Removes a tab from the window. Its browser is destroyed once the view is
  // released, and OnBrowserClosed() is called then.
  void RemoveTab(size_t index);
  // Removes a tab and keeps a neighbouring tab active.
  void RemoveTabAndShowNeighbour(size_t index);
  void NavigateActiveTab(const std::string& input);
  // Opens pawnet://downloads in a new tab.
  void OpenDownloadsPage();
  // Adds or removes the active page from the bookmarks, and updates the star.
  void ToggleBookmarkForActiveTab();
  void UpdateBookmarkButton();
  // A toolbar or find bar button, recoloured with the browser's colours.
  CefRefPtr<CefLabelButton> ChromeButton(const std::string& text,
                                         std::function<void()> on_press);
  // Sets the theme colours used by the textfields and the window.
  void ApplyThemeColors(CefRefPtr<CefWindow> window);
  // Colours the toolbar buttons to match the toolbar colour.
  void ApplyChromeColors();
  // Opens the tabs of the last session when that setting is on, and the home
  // page otherwise or when there were none.
  void OpenStartTabs();
  CefRefPtr<CefBrowser> ActiveBrowser();
  // Runs |task| on the UI thread after the current event: shortcuts can close
  // the browser that reported them, which must not happen inside its callback.
  void Post(std::function<void()> task);
  void SelectTabOffset(int offset);
  void FocusAddressBar();
  void ShowFindBar();
  void HideFindBar();
  void FindInPage(bool forward);
  // Adds |delta| to the zoom level of the active page; 0 resets it.
  void Zoom(double delta);
  void ShowDevTools();
  void ReopenClosedTab();
  // Quits the application once the window and all its browsers are gone.
  void FinishIfDone();
  // Returns tabs_.size() when no tab has |tab_id|.
  size_t IndexOfTab(int tab_id) const;

  Settings settings_;
  // Shared with the panels' colour delegates, which reapply it on theme changes.
  std::shared_ptr<cef_color_t> toolbar_color_;
  CefRefPtr<CefWindow> window_;
  CefRefPtr<CefPanel> toolbar_;
  CefRefPtr<CefPanel> tab_strip_;
  CefRefPtr<CefPanel> content_;
  CefRefPtr<CefTextfield> address_bar_;
  CefRefPtr<CefLabelButton> bookmark_button_;
  std::vector<CefRefPtr<CefLabelButton>> chrome_buttons_;
  CefRefPtr<CefPanel> find_bar_;
  CefRefPtr<CefTextfield> find_field_;
  CefRefPtr<CefLabelButton> find_count_;
  std::string last_find_text_;
  // Shared by every private tab, created with the first one.
  CefRefPtr<CefRequestContext> private_context_;
  // Addresses of closed tabs, most recent last, for Ctrl+Shift+T.
  std::vector<std::string> closed_tabs_;
  CefRefPtr<CefLabelButton> download_button_;
  std::vector<Tab> tabs_;
  size_t active_tab_ = 0;
  int next_tab_id_ = 1;

  // Browsers that have not reported OnBeforeClose yet. Their clients point
  // back to this object, so |self_| keeps it alive until they are all gone.
  int open_browsers_ = 0;
  bool window_destroyed_ = false;
  CefRefPtr<BrowserWindow> self_;

  IMPLEMENT_REFCOUNTING(BrowserWindow);
};

#endif  // PAWNET_SRC_BROWSER_WINDOW_H_
