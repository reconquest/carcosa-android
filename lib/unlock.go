package main

// #include "c/_/error.h"
// #include "c/unlock.h"
import "C"

//export Unlock
func Unlock(in C.unlock_in, out *C.unlock_out) C.error {
	session := state.Load()
	if session == nil {
		return CError(errSessionExpired)
	}

	var (
		id    = GoString(in.id)
		key   = GoString(in.key)
		cache = in.cache > 0
	)

	tokens, err := session.Unlock(id, key, cache)
	if err != nil {
		return CError(err)
	}

	out.tokens = C.int(tokens)

	return CError(nil)
}
