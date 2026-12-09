package main

// #include "c/_/string.h"
// #include "c/_/error.h"
// #include "c/state.h"
import "C"

import (
	"errors"
	"os"
	"path/filepath"
	"sync/atomic"

	lib_state "github.com/reconquest/carcosa-android/lib/state"
)

var state atomic.Pointer[lib_state.State]
var errSessionExpired = errors.New("session expired; unlock Carcosa again")

//export Init
func Init(in C.init_in) C.error {
	var (
		root = GoString(in.root)
		pin  = GoString(in.pin)
	)

	os.Stderr.Close()
	os.Stderr, _ = os.OpenFile(
		filepath.Join(root, "stderr.log"),
		os.O_CREATE|os.O_WRONLY|os.O_APPEND,
		0644,
	)

	state.Store(lib_state.NewState(root, pin))

	return CError(nil)
}

//export HasState
func HasState() C.bool {
	return state.Load() != nil
}

//export Destroy
func Destroy() {
	state.Store(nil)
}
