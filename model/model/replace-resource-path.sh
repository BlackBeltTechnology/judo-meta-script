#!/bin/bash

CURR_DIR="$( cd "$( dirname "${BASH_SOURCE[0]}" )" && pwd )"

if [ -z $1 ]; then
    to_be_replaced="\.\./\.\."
else
    to_be_replaced=$1
fi

function replacer () {
    file=$(find $CURR_DIR | grep $1)
   
    replacement="platform:\/resource"

    iterations=0
    while [ $(grep "$to_be_replaced" $file -c) -gt 0 ]; do
        sed -i "s/$to_be_replaced/$replacement/" $file
        ((iterations=iterations+1))
    done
    echo "$iterations replace iterations ran on file $file"
}

replacer ".ecore"
replacer ".genmodel"
