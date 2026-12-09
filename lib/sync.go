package main

// #include "c/_/error.h"
// #include "c/sync.h"
import "C"

//export Sync
func Sync() C.error {
	session := state.Load()
	if session == nil {
		return CError(errSessionExpired)
	}

	err := session.Sync()
	if err != nil {
		return CError(err)
	}

	return CError(nil)
}
