#ifndef PAWNET_SRC_SESSION_H_
#define PAWNET_SRC_SESSION_H_

#include <string>
#include <vector>

// The tabs that were open when the window last closed, kept in session.json
// next to the configuration file. Private tabs are never saved.

std::vector<std::string> LoadSession();
bool SaveSession(const std::vector<std::string>& urls, std::string* error);

#endif  // PAWNET_SRC_SESSION_H_
