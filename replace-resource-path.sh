#!/bin/bash

CURR_DIR=$( cd $( dirname "$0" ) && pwd -P )

cd model/model

target="\.\.\/\.\."
replacement="platform:\/resource"

function replacer () {
    file=$1

    i=0
    while [ $(grep "$target" $file -c) -gt 0 ]; do
        sed -i "s/$target/$replacement/" $file
        ((i=i+1))
    done
    echo "$i replace iterations ran on file $file"
}

replacer script.ecore
replacer script.genmodel
